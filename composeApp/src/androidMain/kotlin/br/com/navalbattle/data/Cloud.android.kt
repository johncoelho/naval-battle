package br.com.navalbattle.data

import br.com.navalbattle.game.ReferralInvite
import br.com.navalbattle.game.ReferralRedeem
import br.com.navalbattle.game.ReferralSettle
import br.com.navalbattle.game.WelcomeGift
import br.com.navalbattle.game.WeeklyClaim
import br.com.navalbattle.game.WeeklyStatus
import br.com.navalbattle.game.LaunchNoticeStatus

import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Cliente HTTP direto contra a API REST do Supabase. Sem biblioteca de rede:
 * são cinco chamadas simples e o APK continua leve.
 */
actual class CloudApi actual constructor() {

    actual suspend fun signUp(
        email: String,
        password: String,
        username: String
    ): CloudResult<Session> = call {
        val body = JSONObject()
            .put("email", email)
            .put("password", password)
            .put("data", JSONObject().put("username", username))
        val json = post("/auth/v1/signup", body, token = null)
        val session = sessionOf(json, fallbackName = username)
            ?: return@call CloudResult.Fail(
                "Conta criada. Confirme o e-mail e entre para sincronizar."
            )
        // primeira gravação: a linha da carreira nasce junto com a conta
        CloudResult.Ok(session)
    }

    actual suspend fun signIn(email: String, password: String): CloudResult<Session> = call {
        val body = JSONObject().put("email", email).put("password", password)
        val json = post("/auth/v1/token?grant_type=password", body, token = null)
        val session = sessionOf(json, fallbackName = email.substringBefore("@"))
            ?: return@call CloudResult.Fail("Não consegui abrir a sessão.")
        CloudResult.Ok(session)
    }

    actual suspend fun signInWithGoogle(idToken: String): CloudResult<Session> = call {
        val body = JSONObject().put("provider", "google").put("id_token", idToken)
        val json = post("/auth/v1/token?grant_type=id_token", body, token = null)
        val session = sessionOf(json, fallbackName = "Comandante")
            ?: return@call CloudResult.Fail("Não consegui abrir a sessão com o Google.")
        CloudResult.Ok(session)
    }

    actual suspend fun signInWithApple(idToken: String, nonce: String): CloudResult<Session> =
        CloudResult.Fail("Entrar com a Apple não está disponível neste aparelho.")

    // vincular Apple/Google é do iPhone (#63); no Android a Apple não existe
    actual suspend fun linkIdentity(session: Session, provider: String, idToken: String, nonce: String?): CloudResult<Session> =
        CloudResult.Fail("Vincular contas não está disponível neste aparelho.")

    actual suspend fun authProviders(session: Session): CloudResult<List<String>> = call {
        val providers = JSONObject(get("/auth/v1/user", session.accessToken))
            .optJSONObject("app_metadata")?.optJSONArray("providers")
        CloudResult.Ok((0 until (providers?.length() ?: 0)).mapNotNull { providers?.optString(it)?.takeIf { p -> p.isNotBlank() } })
    }

    actual suspend fun revokeApple(session: Session, authorizationCode: String): CloudResult<Boolean> = call {
        val o = JSONObject(post("/functions/v1/apple-revoke", JSONObject().put("code", authorizationCode), token = session.accessToken))
        CloudResult.Ok(o.optBoolean("revoked", false))
    }

    actual suspend fun refresh(refreshToken: String): CloudResult<Session> = call {
        val body = JSONObject().put("refresh_token", refreshToken)
        val json = post("/auth/v1/token?grant_type=refresh_token", body, token = null)
        val session = sessionOf(json, fallbackName = "Comandante")
            ?: return@call CloudResult.Fail("Sessão expirada.")
        CloudResult.Ok(session)
    }

    actual suspend fun loadProfile(session: Session): CloudResult<CloudProfile?> = call {
        val json = get("/rest/v1/profiles?id=eq.${session.userId}&select=*", session.accessToken)
        val arr = JSONArray(json)
        if (arr.length() == 0) return@call CloudResult.Ok(null)
        val o = arr.getJSONObject(0)
        CloudResult.Ok(
            CloudProfile(
                username = o.optString("username", session.username),
                insignia = o.optString("insignia", "anc"),
                avatar = o.optString("avatar", "om1"),
                langCode = o.optString("lang_code", ""),
                xp = o.optInt("xp"),
                credits = o.optInt("credits", 500),
                matches = o.optInt("matches"),
                wins = o.optInt("wins"),
                shots = o.optInt("shots"),
                hits = o.optInt("hits"),
                sunk = o.optInt("sunk"),
                streak = o.optInt("streak"),
                bestStreak = o.optInt("best_streak"),
                owned = o.optString("owned", "std,br"),
                equipped = o.optString("equipped", "br"),
                fleets = o.optString("fleets", "std"),
                fleet = o.optString("fleet", "std"),
                countryCode = o.optCountry()
            )
        )
    }

    actual suspend fun saveProfile(session: Session, profile: CloudProfile): CloudResult<Unit> =
        call {
            val body = JSONObject()
                .put("id", session.userId)
                .put("email", session.email)
                .put("username", profile.username)
                .put("insignia", profile.insignia)
                .put("avatar", profile.avatar)
                .put("lang_code", profile.langCode)
                .put("xp", profile.xp)
                .put("matches", profile.matches)
                .put("wins", profile.wins)
                .put("shots", profile.shots)
                .put("hits", profile.hits)
                .put("sunk", profile.sunk)
                .put("streak", profile.streak)
                .put("best_streak", profile.bestStreak)
                .put("owned", profile.owned)
                .put("equipped", profile.equipped)
                .put("fleets", profile.fleets)
                .put("fleet", profile.fleet)
            // bandeira (#124): só quando o jogador escolheu; "" = "Prefiro não mostrar" (o servidor grava nulo)
            profile.countryCode?.let { body.put("country_code", it) }
            // upsert: cria a linha na primeira vez, atualiza nas seguintes
            post(
                path = "/rest/v1/profiles?on_conflict=id",
                body = body,
                token = session.accessToken,
                prefer = "resolution=merge-duplicates,return=minimal"
            )
            CloudResult.Ok(Unit)
        }

    actual suspend fun updatePassword(session: Session, newPassword: String): CloudResult<Unit> = call {
        val body = JSONObject().put("password", newPassword)
        put("/auth/v1/user", body, session.accessToken)
        CloudResult.Ok(Unit)
    }

    actual suspend fun accountHasPassword(session: Session): CloudResult<Boolean> = call {
        val arr = JSONArray(post("/rest/v1/rpc/account_has_password", JSONObject(), token = session.accessToken))
        val row = if (arr.length() == 0) null else arr.getJSONObject(0)
        CloudResult.Ok(row?.optBoolean("has_password", true) ?: true)
    }

    actual suspend fun sendPasswordReset(email: String): CloudResult<Unit> = call {
        val body = JSONObject().put("email", email)
        post("/auth/v1/recover", body, token = null)
        CloudResult.Ok(Unit)
    }

    // ------------------------------------------------------------------ modo online

    actual suspend fun createOnlineMatch(
        session: Session,
        mode: String,
        quick: Boolean,
        inviteCode: String?,
        hostName: String,
        invitedId: String?,
        ranked: Boolean
    ): CloudResult<OnlineMatch> = call {
        val body = JSONObject()
            .put("host_id", session.userId)
            .put("host_name", hostName)
            .put("mode", mode)
            .put("is_quick_match", quick)
            .put("invite_code", inviteCode)
            .put("invited_id", invitedId)
            .put("ranked", ranked)
        val json = post(
            "/rest/v1/online_matches",
            body,
            token = session.accessToken,
            prefer = "return=representation"
        )
        val row = JSONArray(json).getJSONObject(0)
        CloudResult.Ok(matchOf(row))
    }

    actual suspend fun findQuickMatch(session: Session, mode: String, ranked: Boolean): CloudResult<OnlineMatch?> = call {
        val json = get(
            "/rest/v1/online_matches?status=eq.waiting&is_quick_match=is.true" +
                "&mode=eq.$mode&ranked=is.$ranked&host_id=neq.${session.userId}&order=created_at.asc&limit=1",
            session.accessToken
        )
        val arr = JSONArray(json)
        CloudResult.Ok(if (arr.length() == 0) null else matchOf(arr.getJSONObject(0)))
    }

    actual suspend fun findQuickOffer(
        session: Session,
        casual: Boolean,
        ranked: Boolean,
        ignored: Set<String>
    ): CloudResult<OnlineMatch?> = call {
        val body = JSONObject().put("p_casual", casual).put("p_ranked", ranked)
        val json = post("/rest/v1/rpc/find_quick_offer", body, token = session.accessToken)
        val arr = JSONArray(json)
        val offer = (0 until arr.length())
            .map { i -> matchOf(arr.getJSONObject(i)) }
            .firstOrNull { it.id !in ignored }
        CloudResult.Ok(offer)
    }

    actual suspend fun findMatchByCode(session: Session, code: String): CloudResult<OnlineMatch?> = call {
        val json = get(
            "/rest/v1/online_matches?invite_code=eq.$code&status=eq.waiting&limit=1",
            session.accessToken
        )
        val arr = JSONArray(json)
        CloudResult.Ok(if (arr.length() == 0) null else matchOf(arr.getJSONObject(0)))
    }

    actual suspend fun findPendingInvite(session: Session): CloudResult<OnlineMatch?> = call {
        val json = get(
            "/rest/v1/online_matches?status=eq.waiting&invited_id=eq.${session.userId}" +
                "&order=created_at.desc&limit=1",
            session.accessToken
        )
        val arr = JSONArray(json)
        CloudResult.Ok(if (arr.length() == 0) null else matchOf(arr.getJSONObject(0)))
    }

    actual suspend fun deleteAccount(session: Session): CloudResult<Unit> = call {
        post("/rest/v1/rpc/delete_my_account", JSONObject(), token = session.accessToken)
        CloudResult.Ok(Unit)
    }

    actual suspend fun registerPushToken(session: Session?, token: String, platform: String): CloudResult<Unit> = call {
        val body = JSONObject().put("p_token", token).put("p_platform", platform)
        post("/rest/v1/rpc/register_push_token", body, token = session?.accessToken)
        CloudResult.Ok(Unit)
    }

    actual suspend fun reportDeviceCheck(
        session: Session,
        testLab: Boolean,
        appVersion: String,
        platform: String
    ): CloudResult<Unit> = call {
        val body = JSONObject()
            .put("p_test_lab", testLab)
            .put("p_app_version", appVersion)
            .put("p_platform", platform)
        post("/rest/v1/rpc/report_device_check", body, token = session.accessToken)
        CloudResult.Ok(Unit)
    }

    actual suspend fun unregisterPushToken(session: Session, token: String): CloudResult<Unit> = call {
        post("/rest/v1/rpc/unregister_push_token", JSONObject().put("p_token", token), token = session.accessToken)
        CloudResult.Ok(Unit)
    }

    actual suspend fun declineOnlineInvite(session: Session, matchId: String): CloudResult<Unit> = call {
        val body = JSONObject().put("p_match_id", matchId)
        post("/rest/v1/rpc/decline_online_invite", body, token = session.accessToken)
        CloudResult.Ok(Unit)
    }

    actual suspend fun joinOnlineMatch(
        session: Session,
        matchId: String,
        guestName: String
    ): CloudResult<OnlineMatch?> = call {
        // via função (ver online.sql): HttpURLConnection não manda PATCH, e a
        // condição "guest_id ainda nulo" dentro da função é a trava contra dois
        // convidados entrando na mesma sala ao mesmo tempo
        val body = JSONObject()
            .put("p_match_id", matchId)
            .put("p_guest_name", guestName)
        val json = post("/rest/v1/rpc/join_online_match", body, token = session.accessToken)
        val arr = JSONArray(json)
        CloudResult.Ok(if (arr.length() == 0) null else matchOf(arr.getJSONObject(0)))
    }

    actual suspend fun getOnlineMatch(session: Session, matchId: String): CloudResult<OnlineMatch?> = call {
        val json = get("/rest/v1/online_matches?id=eq.$matchId&limit=1", session.accessToken)
        val arr = JSONArray(json)
        CloudResult.Ok(if (arr.length() == 0) null else matchOf(arr.getJSONObject(0)))
    }

    actual suspend fun closeOnlineMatch(session: Session, matchId: String, status: String): CloudResult<Unit> = call {
        val body = JSONObject().put("p_match_id", matchId).put("p_status", status)
        post("/rest/v1/rpc/close_online_match", body, token = session.accessToken)
        CloudResult.Ok(Unit)
    }

    actual suspend fun sendOnlineMessage(
        session: Session,
        matchId: String,
        body: String,
        clientSeq: Int
    ): CloudResult<Unit> = call {
        val json = JSONObject()
            .put("match_id", matchId)
            .put("sender_id", session.userId)
            .put("body", body)
            .put("client_seq", clientSeq)
        // reenvio da mesma jogada (a confirmação se perdeu) cai no índice único e é ignorado
        post(
            "/rest/v1/online_messages?on_conflict=match_id,sender_id,client_seq",
            json,
            token = session.accessToken,
            prefer = "return=minimal,resolution=ignore-duplicates"
        )
        CloudResult.Ok(Unit)
    }

    actual suspend fun onlineHeartbeat(session: Session, matchId: String): CloudResult<Int?> = call {
        val body = JSONObject().put("p_match_id", matchId)
        val arr = JSONArray(post("/rest/v1/rpc/online_heartbeat", body, token = session.accessToken))
        val row = if (arr.length() == 0) null else arr.getJSONObject(0)
        CloudResult.Ok(row?.takeIf { !it.isNull("opponent_seen_secs") }?.getInt("opponent_seen_secs"))
    }

    actual suspend fun pollOnlineMessages(
        session: Session,
        matchId: String,
        afterId: Long
    ): CloudResult<List<OnlineMessage>> = call {
        val json = get(
            "/rest/v1/online_messages?match_id=eq.$matchId&id=gt.$afterId&order=id.asc" +
                "&select=id,sender_id,body",
            session.accessToken
        )
        val arr = JSONArray(json)
        val list = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            OnlineMessage(id = o.getLong("id"), senderId = o.getString("sender_id"), body = o.getString("body"))
        }
        CloudResult.Ok(list)
    }

    // ------------------------------------------------------------------ amigos

    actual suspend fun searchCommander(session: Session, query: String): CloudResult<List<CommanderHit>> = call {
        val body = JSONObject().put("query", query)
        val json = post("/rest/v1/rpc/search_commander", body, token = session.accessToken)
        val arr = JSONArray(json)
        val list = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            CommanderHit(id = o.getString("id"), username = o.getString("username"), avatar = o.optString("avatar"))
        }
        CloudResult.Ok(list)
    }

    actual suspend fun sendFriendRequest(
        session: Session,
        addresseeId: String,
        myUsername: String,
        theirUsername: String
    ): CloudResult<Unit> = call {
        val body = JSONObject()
            .put("requester_id", session.userId)
            .put("addressee_id", addresseeId)
            .put("requester_username", myUsername)
            .put("addressee_username", theirUsername)
        post("/rest/v1/friendships", body, token = session.accessToken, prefer = "return=minimal")
        CloudResult.Ok(Unit)
    }

    actual suspend fun respondFriendRequest(
        session: Session,
        friendshipId: String,
        accept: Boolean
    ): CloudResult<Unit> = call {
        val body = JSONObject().put("p_friendship_id", friendshipId).put("p_accept", accept)
        post("/rest/v1/rpc/respond_friend_request", body, token = session.accessToken)
        CloudResult.Ok(Unit)
    }

    actual suspend fun removeFriendship(session: Session, friendshipId: String): CloudResult<Unit> = call {
        delete("/rest/v1/friendships?id=eq.$friendshipId", session.accessToken)
        CloudResult.Ok(Unit)
    }

    actual suspend fun listFriendships(session: Session): CloudResult<List<Friendship>> = call {
        val json = get(
            "/rest/v1/friendships?or=(requester_id.eq.${session.userId},addressee_id.eq.${session.userId})",
            session.accessToken
        )
        val arr = JSONArray(json)
        val list = (0 until arr.length()).map { i -> friendshipOf(arr.getJSONObject(i)) }
        CloudResult.Ok(list)
    }

    actual suspend fun friendAvatars(session: Session): CloudResult<Map<String, String>> = call {
        val arr = JSONArray(post("/rest/v1/rpc/friend_avatars", JSONObject(), token = session.accessToken))
        CloudResult.Ok((0 until arr.length()).associate { i ->
            val o = arr.getJSONObject(i)
            o.optString("user_id") to o.optString("avatar")
        })
    }

    actual suspend fun declineQuickOffer(session: Session, matchId: String): CloudResult<Unit> = call {
        post("/rest/v1/rpc/decline_quick_offer", JSONObject().put("p_match_id", matchId), token = session.accessToken)
        CloudResult.Ok(Unit)
    }

    actual suspend fun touchPresence(session: Session, state: String, acceptInvites: Boolean, friendOnlinePush: Boolean): CloudResult<Unit> = call {
        val body = JSONObject().put("p_state", state).put("p_accept_invites", acceptInvites)
            .put("p_friend_online_push", friendOnlinePush)
        post("/rest/v1/rpc/touch_presence", body, token = session.accessToken)
        CloudResult.Ok(Unit)
    }

    actual suspend fun friendPresence(session: Session): CloudResult<Map<String, FriendPresence>> = call {
        val arr = JSONArray(post("/rest/v1/rpc/friend_presence", JSONObject(), token = session.accessToken))
        CloudResult.Ok((0 until arr.length()).associate { i ->
            val o = arr.getJSONObject(i)
            o.optString("user_id") to FriendPresence(
                seenSecs = if (o.isNull("seen_secs")) -1 else o.optInt("seen_secs", -1),
                inMatch = o.optString("state") == "in_match",
                acceptsInvites = o.optBoolean("accepts_invites", true),
                xp = o.optInt("xp", -1)
            )
        })
    }

    actual suspend fun friendRankedAllowed(session: Session): CloudResult<Boolean> = call {
        val arr = JSONArray(post("/rest/v1/rpc/friend_ranked_allowed", JSONObject(), token = session.accessToken))
        CloudResult.Ok(arr.length() > 0 && arr.getJSONObject(0).optBoolean("allowed", false))
    }

    actual suspend fun friendProfile(session: Session, friendId: String): CloudResult<FriendProfile?> = call {
        val body = JSONObject().put("p_friend_id", friendId)
        val json = post("/rest/v1/rpc/friend_profile", body, token = session.accessToken)
        val arr = JSONArray(json)
        if (arr.length() == 0) return@call CloudResult.Ok(null)
        val o = arr.getJSONObject(0)
        CloudResult.Ok(
            FriendProfile(
                username = o.optString("username"),
                insignia = o.optString("insignia", "anc"),
                xp = o.optInt("xp"),
                matches = o.optInt("matches"),
                wins = o.optInt("wins"),
                bestStreak = o.optInt("best_streak"),
                rankedRating = o.optInt("ranked_rating", 1000),
                avatar = o.optString("avatar")
            )
        )
    }

    actual suspend fun opponentProfile(session: Session, userId: String): CloudResult<OpponentProfile?> = call {
        val body = JSONObject().put("p_user_id", userId)
        val json = post("/rest/v1/rpc/opponent_profile", body, token = session.accessToken)
        val arr = JSONArray(json)
        if (arr.length() == 0) return@call CloudResult.Ok(null)
        val o = arr.getJSONObject(0)
        CloudResult.Ok(
            OpponentProfile(
                username = o.optString("username"),
                insignia = o.optString("insignia", "anc"),
                avatar = o.optString("avatar", "om1"),
                xp = o.optInt("xp"),
                rankedRating = o.optInt("ranked_rating", 1000),
                countryCode = o.optCountry()
            )
        )
    }

    // ------------------------------------------------------------------ ranqueada e temporadas

    actual suspend fun currentSeason(session: Session): CloudResult<SeasonInfo> = call {
        val json = get("/rest/v1/rpc/current_season", session.accessToken)
        val o = JSONArray(json).getJSONObject(0)
        CloudResult.Ok(SeasonInfo(seasonKey = o.getString("season_key"), name = o.getString("name")))
    }

    actual suspend fun leaderboardOverall(session: Session, limit: Int): CloudResult<List<LeaderboardEntry>> = call {
        val body = JSONObject().put("p_limit", limit)
        val json = post("/rest/v1/rpc/leaderboard_overall", body, token = session.accessToken)
        val arr = JSONArray(json)
        val list = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            LeaderboardEntry(
                userId = o.getString("user_id"),
                username = o.optString("username"),
                insignia = o.optString("insignia", "anc"),
                avatar = o.optString("avatar", "om1"),
                rating = o.optInt("rating"),
                matches = o.optInt("matches"),
                wins = o.optInt("wins"),
                countryCode = o.optCountry()
            )
        }
        CloudResult.Ok(list)
    }

    actual suspend fun leaderboardSeason(session: Session, limit: Int): CloudResult<List<LeaderboardEntry>> = call {
        val body = JSONObject().put("p_limit", limit)
        val json = post("/rest/v1/rpc/leaderboard_season", body, token = session.accessToken)
        val arr = JSONArray(json)
        val list = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            LeaderboardEntry(
                userId = o.getString("user_id"),
                username = o.optString("username"),
                insignia = o.optString("insignia", "anc"),
                avatar = o.optString("avatar", "om1"),
                rating = o.optInt("points"),
                matches = o.optInt("matches"),
                wins = o.optInt("wins"),
                countryCode = o.optCountry()
            )
        }
        CloudResult.Ok(list)
    }

    actual suspend fun myRank(session: Session, season: Boolean): CloudResult<MyRank?> = call {
        val body = JSONObject().put("p_season", season)
        val json = post("/rest/v1/rpc/my_rank", body, token = session.accessToken)
        val arr = JSONArray(json)
        if (arr.length() == 0) return@call CloudResult.Ok(null)
        val o = arr.getJSONObject(0)
        CloudResult.Ok(MyRank(position = o.getLong("position"), rating = o.getInt("rating")))
    }

    actual suspend fun seasonTrophies(session: Session, seasonKey: String?): CloudResult<List<SeasonTrophy>> = call {
        val body = JSONObject().apply { if (seasonKey != null) put("p_season_key", seasonKey) }
        val json = post("/rest/v1/rpc/season_trophies", body, token = session.accessToken)
        val arr = JSONArray(json)
        val list = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            SeasonTrophy(
                userId = o.getString("user_id"),
                username = o.optString("username"),
                insignia = o.optString("insignia", "anc"),
                avatar = o.optString("avatar", "om1"),
                points = o.optInt("points"),
                position = o.getLong("position"),
                tier = if (o.isNull("tier")) null else o.optString("tier")
            )
        }
        CloudResult.Ok(list)
    }

    actual suspend fun recordRankedResult(
        session: Session,
        matchId: String,
        won: Boolean,
        accuracy: Int,
        shipsLeft: Int
    ): CloudResult<RankedOutcome?> = call {
        val body = JSONObject()
            .put("p_match_id", matchId)
            .put("p_won", won)
            .put("p_accuracy", accuracy)
            .put("p_ships_left", shipsLeft)
        // função que devolve tabela: o PostgREST responde com um array (vazio
        // quando a sala não é ranqueada ou o comandante não está nela)
        val json = post("/rest/v1/rpc/record_ranked_result", body, token = session.accessToken)
        val arr = runCatching { JSONArray(json) }.getOrNull()
        if (arr == null || arr.length() == 0) return@call CloudResult.Ok(null)
        val o = arr.getJSONObject(0)
        CloudResult.Ok(
            RankedOutcome(
                pointsDelta = o.optInt("points_delta"),
                seasonPoints = o.optInt("season_points", 1000),
                seasonPosition = o.optInt("season_position"),
                seasonName = o.optString("season_name"),
                seasonMatches = o.optInt("season_matches"),
                seasonWins = o.optInt("season_wins"),
                accepted = o.optBoolean("accepted", false),
                basePoints = o.optInt("base_points"),
                bonusPoints = o.optInt("bonus_points")
            )
        )
    }

    actual suspend fun botWaitInfo(session: Session): CloudResult<BotWaitInfo?> = call {
        val json = post("/rest/v1/rpc/bot_wait_info", JSONObject(), token = session.accessToken)
        val arr = runCatching { JSONArray(json) }.getOrNull()
        if (arr == null || arr.length() == 0) return@call CloudResult.Ok(null)
        val o = arr.getJSONObject(0)
        CloudResult.Ok(
            BotWaitInfo(
                on = o.optBoolean("bot_on", false),
                waitCasualSeconds = o.optInt("wait_casual", 30),
                waitRankedSeconds = o.optInt("wait_ranked", 45),
                casualOk = o.optBoolean("casual_ok", false),
                rankedOk = o.optBoolean("ranked_ok", false)
            )
        )
    }

    actual suspend fun cancelQuickRoom(session: Session, matchId: String): CloudResult<String> = call {
        val json = post("/rest/v1/rpc/cancel_quick_room", JSONObject().put("p_match_id", matchId), token = session.accessToken)
        val arr = runCatching { JSONArray(json) }.getOrNull()
        CloudResult.Ok(if (arr == null || arr.length() == 0) "invalid" else arr.getJSONObject(0).optString("outcome", "invalid"))
    }

    actual suspend fun botMatchStart(
        session: Session, mode: String, roomId: String, persona: String, appVersion: String
    ): CloudResult<BotStart?> = call {
        val body = JSONObject().put("p_mode", mode).put("p_room", roomId).put("p_persona", persona).put("p_app_version", appVersion)
        val json = post("/rest/v1/rpc/bot_match_start", body, token = session.accessToken)
        val arr = runCatching { JSONArray(json) }.getOrNull()
        if (arr == null || arr.length() == 0) return@call CloudResult.Ok(null)
        val o = arr.getJSONObject(0)
        CloudResult.Ok(
            BotStart(
                outcome = o.optString("outcome", "invalid"),
                id = if (o.isNull("bot_id")) null else o.optString("bot_id"),
                rating = o.optInt("bot_rating", 1000),
                level = o.optString("level", "easy"),
                ranked = o.optBoolean("ranked", false)
            )
        )
    }

    actual suspend fun botMatchStats(session: Session, botId: String, shots: Int, hits: Int, sunk: Int, turns: Int): CloudResult<Unit> = call {
        val body = JSONObject().put("p_id", botId).put("p_shots", shots).put("p_hits", hits).put("p_sunk", sunk).put("p_turns", turns)
        post("/rest/v1/rpc/bot_match_stats", body, token = session.accessToken)
        CloudResult.Ok(Unit)
    }

    actual suspend fun botRematchStart(session: Session, prevBotId: String, persona: String, appVersion: String): CloudResult<BotStart?> = call {
        val body = JSONObject().put("p_prev", prevBotId).put("p_persona", persona).put("p_app_version", appVersion)
        val json = post("/rest/v1/rpc/bot_rematch_start", body, token = session.accessToken)
        val arr = runCatching { JSONArray(json) }.getOrNull()
        if (arr == null || arr.length() == 0) return@call CloudResult.Ok(null)
        val o = arr.getJSONObject(0)
        CloudResult.Ok(
            BotStart(
                outcome = o.optString("outcome", "invalid"),
                id = if (o.isNull("bot_id")) null else o.optString("bot_id"),
                rating = o.optInt("bot_rating", 1000),
                level = o.optString("level", "easy"),
                ranked = o.optBoolean("ranked", false)
            )
        )
    }

    actual suspend fun botMatchReport(session: Session, botId: String, won: Boolean): CloudResult<Unit> = call {
        post("/rest/v1/rpc/bot_match_report", JSONObject().put("p_id", botId).put("p_won", won), token = session.accessToken)
        CloudResult.Ok(Unit)
    }

    actual suspend fun logFunnelEvent(session: Session, event: String, origin: String, platform: String): CloudResult<Unit> = call {
        val body = JSONObject().put("p_event", event).put("p_origin", origin).put("p_platform", platform)
        post("/rest/v1/rpc/log_funnel_event", body, token = session.accessToken)
        CloudResult.Ok(Unit)
    }

    actual suspend fun logFunnelOpen(
        session: Session?, event: String, origin: String, platform: String, interno: Boolean, backlog: List<String>
    ): CloudResult<Boolean> = call {
        val body = JSONObject().put("p_event", event).put("p_origin", origin).put("p_platform", platform)
            .put("p_interno", interno).put("p_backlog", JSONArray(backlog))
        val text = post("/rest/v1/rpc/log_funnel_open", body, token = session?.accessToken)
        CloudResult.Ok(text.trim() == "true")
    }

    actual suspend fun recordRankedBotResult(session: Session, botId: String, won: Boolean): CloudResult<BotRankedResult?> = call {
        val json = post(
            "/rest/v1/rpc/record_ranked_bot_result",
            JSONObject().put("p_id", botId).put("p_won", won),
            token = session.accessToken
        )
        val arr = runCatching { JSONArray(json) }.getOrNull()
        if (arr == null || arr.length() == 0) return@call CloudResult.Ok(null)
        val o = arr.getJSONObject(0)
        CloudResult.Ok(
            BotRankedResult(
                outcome = o.optString("outcome", "invalid"),
                ranked = RankedOutcome(
                    pointsDelta = o.optInt("points_delta"),
                    seasonPoints = o.optInt("season_points", 1000),
                    seasonPosition = o.optInt("season_position"),
                    seasonName = o.optString("season_name"),
                    seasonMatches = o.optInt("season_matches"),
                    seasonWins = o.optInt("season_wins"),
                    accepted = o.optBoolean("accepted", false),
                    basePoints = o.optInt("base_points"),
                    bonusPoints = o.optInt("bonus_points")
                )
            )
        )
    }

    actual suspend fun resolveWalkover(session: Session, matchId: String): CloudResult<WalkoverOutcome?> = call {
        val body = JSONObject().put("p_match_id", matchId)
        val json = post("/rest/v1/rpc/resolve_walkover", body, token = session.accessToken)
        val arr = runCatching { JSONArray(json) }.getOrNull()
        if (arr == null || arr.length() == 0) return@call CloudResult.Ok(null)
        val o = arr.getJSONObject(0)
        val wasRanked = o.optBoolean("was_ranked", false)
        val outcome = o.optString("outcome")
        val settled = outcome == "resolved" || outcome == "already"
        CloudResult.Ok(
            WalkoverOutcome(
                outcome = outcome,
                winnerId = if (o.isNull("winner")) null else o.optString("winner"),
                wasRanked = wasRanked,
                ranked = if (wasRanked && settled) RankedOutcome(
                    pointsDelta = o.optInt("points_delta"),
                    seasonPoints = o.optInt("season_points", 1000),
                    seasonPosition = o.optInt("season_position"),
                    seasonName = if (o.isNull("season_name")) "" else o.optString("season_name"),
                    seasonMatches = o.optInt("season_matches"),
                    seasonWins = o.optInt("season_wins"),
                    accepted = o.optBoolean("accepted", false),
                    basePoints = o.optInt("base_points"),
                    bonusPoints = o.optInt("bonus_points")
                ) else null,
                milesRefunded = o.optBoolean("miles_refunded", false)
            )
        )
    }

    // ------------------------------------------------------------------ feedback e badges

    actual suspend fun submitFeedback(
        session: Session,
        kind: String,
        message: String,
        appVersion: String,
        platform: String,
        lang: String
    ): CloudResult<Unit> = call {
        val body = JSONObject()
            .put("p_kind", kind)
            .put("p_message", message)
            .put("p_app_version", appVersion)
            .put("p_platform", platform)
            .put("p_lang", lang)
        post("/rest/v1/rpc/submit_feedback", body, token = session.accessToken)
        CloudResult.Ok(Unit)
    }

    actual suspend fun pendingFeedbackUpdates(session: Session): CloudResult<List<FeedbackUpdate>> = call {
        val json = get(
            "/rest/v1/feedback?user_id=eq.${session.userId}&claimed=is.false&status=neq.pending" +
                "&select=id,kind,status,reward_credits,reward_ability,reward_charges,review_note" +
                "&order=reviewed_at.asc",
            session.accessToken
        )
        val arr = JSONArray(json)
        CloudResult.Ok((0 until arr.length()).map { i -> feedbackOf(arr.getJSONObject(i)) })
    }

    actual suspend fun claimFeedback(session: Session, feedbackId: String): CloudResult<FeedbackUpdate?> = call {
        val body = JSONObject().put("p_feedback_id", feedbackId)
        val json = post("/rest/v1/rpc/claim_feedback", body, token = session.accessToken)
        val arr = JSONArray(json)
        CloudResult.Ok(if (arr.length() == 0) null else feedbackOf(arr.getJSONObject(0)))
    }

    // ------------------------------------------------------------------ economia

    // dobrões pela Google Play (#15): o servidor decide; o aparelho só pede e aplica
    actual suspend fun dobroesStoreStatus(session: Session): CloudResult<DobroesStoreStatus> = call {
        val json = post("/rest/v1/rpc/dobroes_store_status", JSONObject(), token = session.accessToken)
        val o = JSONArray(json).getJSONObject(0)
        CloudResult.Ok(
            DobroesStoreStatus(
                tester = o.optBoolean("beta", false),
                realEnabled = o.optBoolean("real_enabled", false),
                premioEnabled = o.optBoolean("premio_enabled", false),
                premioClaimed = o.optBoolean("premio_claimed", false),
                premioResetsInSeconds = o.optInt("premio_resets_in_seconds", 0),
                vitrineBeta = o.optBoolean("vitrine_beta", false),
                realIosEnabled = o.optBoolean("real_ios_enabled", false)
            )
        )
    }

    // aviso de lançamento (#36): o servidor decide se aparece e qual texto
    actual suspend fun launchNoticeStatus(session: Session?, platform: String): CloudResult<LaunchNoticeStatus> = call {
        val body = JSONObject().put("p_platform", platform)
        val json = post("/rest/v1/rpc/launch_notice_status", body, token = session?.accessToken)
        val o = JSONArray(json).getJSONObject(0)
        CloudResult.Ok(
            LaunchNoticeStatus(
                enabled = o.optBoolean("enabled", false),
                variant = o.optString("variant", "new"),
                seen = o.optBoolean("seen", false)
            )
        )
    }

    actual suspend fun launchNoticeAck(session: Session): CloudResult<Unit> = call {
        post("/rest/v1/rpc/launch_notice_ack", JSONObject(), token = session.accessToken)
        CloudResult.Ok(Unit)
    }

    // Prêmio Beta (#28): RPC do servidor, sem a Play; devolve o texto do status
    actual suspend fun dobroesClaimPremio(session: Session): CloudResult<String> = call {
        val status = post("/rest/v1/rpc/claim_premio_beta", JSONObject(), token = session.accessToken)
        CloudResult.Ok(status.trim().trim('"'))
    }

    actual suspend fun dobroesVerify(
        session: Session,
        productId: String,
        purchaseToken: String,
        origem: String?
    ): CloudResult<DobroesVerifyResult> = call {
        val body = JSONObject().put("product_id", productId).put("purchase_token", purchaseToken)
        if (origem != null) body.put("origem", origem)
        val o = JSONObject(post("/functions/v1/dobroes-verify", body, token = session.accessToken))
        CloudResult.Ok(DobroesVerifyResult(o.optString("status", "unknown"), o.optInt("doubloons", 0)))
    }

    actual suspend fun dobroesPending(session: Session): CloudResult<List<DobroesPending>> = call {
        val arr = JSONArray(post("/rest/v1/rpc/dobroes_pending", JSONObject(), token = session.accessToken))
        CloudResult.Ok(
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                DobroesPending(
                    purchaseToken = o.getString("purchase_token"),
                    doubloons = o.optInt("doubloons", 0),
                    premio = o.optBoolean("premio", false)
                )
            }
        )
    }

    actual suspend fun dobroesAck(session: Session, purchaseToken: String): CloudResult<Unit> = call {
        post("/rest/v1/rpc/dobroes_ack", JSONObject().put("p_token", purchaseToken), token = session.accessToken)
        CloudResult.Ok(Unit)
    }

    // carteira de dobrões no servidor (#34)
    private fun walletOf(o: JSONObject) = WalletState(
        balance = o.optInt("balance", 0),
        wallet = o.optBoolean("wallet", true),
        owned = o.optString("owned", "std,br"),
        fleets = o.optString("fleets", "std")
    )

    actual suspend fun dobroesOpen(session: Session, local: Int, delivered: List<String>): CloudResult<WalletState> = call {
        val body = JSONObject().put("p_local", local).put("p_delivered", JSONArray(delivered))
        val o = JSONArray(post("/rest/v1/rpc/dobroes_open", body, token = session.accessToken)).getJSONObject(0)
        CloudResult.Ok(walletOf(o))
    }

    actual suspend fun dobroesBalance(session: Session): CloudResult<WalletState> = call {
        val o = JSONArray(post("/rest/v1/rpc/dobroes_balance", JSONObject(), token = session.accessToken)).getJSONObject(0)
        CloudResult.Ok(walletOf(o))
    }

    actual suspend fun dobroesBuy(session: Session, kind: String, item: String, request: String?): CloudResult<WalletBuy> = call {
        val body = JSONObject().put("p_kind", kind).put("p_item", item)
        if (request != null) body.put("p_request", request)
        val o = JSONArray(post("/rest/v1/rpc/dobroes_buy", body, token = session.accessToken)).getJSONObject(0)
        CloudResult.Ok(
            WalletBuy(o.optString("status", "unknown"), o.optInt("balance", 0), o.optString("owned", "std,br"), o.optString("fleets", "std"))
        )
    }

    actual suspend fun awardOnlineMatch(
        session: Session, matchId: String, shots: Int, hits: Int, sunk: Int, turns: Int, victory: Boolean
    ): CloudResult<OnlineAwardResult> = call {
        val body = JSONObject().put("p_match_id", matchId).put("p_shots", shots).put("p_hits", hits)
            .put("p_sunk", sunk).put("p_turns", turns).put("p_victory", victory)
        val o = JSONArray(post("/rest/v1/rpc/award_match_any", body, token = session.accessToken)).getJSONObject(0)
        CloudResult.Ok(OnlineAwardResult(o.optString("status", "unknown"), o.optInt("amount", 0), o.optInt("balance", 0)))
    }

    actual suspend fun recentReleases(platform: String): CloudResult<List<AppRelease>> = call {
        val live = if (platform == "ios") "ios_live" else "android_live"
        val arr = JSONArray(
            get(
                "/rest/v1/app_releases?$live=is.true&order=version_code.desc&limit=10" +
                    "&select=version_name,version_code,notes_pt,notes_en,notes_es",
                SupabaseConfig.ANON_KEY
            )
        )
        CloudResult.Ok((0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            AppRelease(
                versionName = o.optString("version_name"),
                versionCode = o.optInt("version_code", 0),
                notesPt = o.optString("notes_pt"),
                notesEn = o.optString("notes_en"),
                notesEs = o.optString("notes_es")
            )
        })
    }

    actual suspend fun dailyStatus(session: Session): CloudResult<DailyStatus> = call {
        val o = JSONArray(post("/rest/v1/rpc/daily_status", JSONObject(), token = session.accessToken)).getJSONObject(0)
        CloudResult.Ok(
            DailyStatus(
                today = o.optString("today"),
                streak = o.optInt("streak", 0),
                checkedIn = o.optBoolean("checked_in", false),
                checkinReward = o.optInt("checkin_reward", 25),
                weekBonus = o.optInt("week_bonus", 300),
                mission = o.optString("mission"),
                missionTarget = o.optInt("mission_target", 1),
                challengeClaimed = o.optBoolean("challenge_claimed", false),
                challengeReward = o.optInt("challenge_reward", 50),
                resetsInSeconds = o.optInt("resets_in_seconds", 0),
                returnReady = o.optBoolean("return_ready", false),
                returnDoubloons = o.optInt("return_doubloons", 0),
                returnMiles = o.optInt("return_miles", 0)
            )
        )
    }

    actual suspend fun dailyCheckin(session: Session): CloudResult<DailyCheckin> = call {
        val o = JSONArray(post("/rest/v1/rpc/daily_checkin", JSONObject(), token = session.accessToken)).getJSONObject(0)
        CloudResult.Ok(
            DailyCheckin(
                streak = o.optInt("streak", 0),
                doubloons = o.optInt("doubloons", 0),
                weekCompleted = o.optBoolean("week_completed", false),
                returnDoubloons = o.optInt("return_doubloons", 0),
                returnMiles = o.optInt("return_miles", 0)
            )
        )
    }

    actual suspend fun claimWelcomeGift(session: Session): CloudResult<WelcomeGift> = call {
        val o = JSONArray(post("/rest/v1/rpc/claim_welcome_gift", JSONObject(), token = session.accessToken)).getJSONObject(0)
        CloudResult.Ok(
            WelcomeGift(
                status = o.optString("status"),
                doubloons = o.optInt("doubloons", 0),
                miles = o.optInt("miles", 0),
                balance = o.optInt("balance", 0)
            )
        )
    }

    actual suspend fun referralMyCode(session: Session): CloudResult<String> = call {
        val o = JSONArray(post("/rest/v1/rpc/referral_my_code", JSONObject(), token = session.accessToken)).getJSONObject(0)
        CloudResult.Ok(o.optString("code"))
    }

    actual suspend fun referralRedeem(session: Session, code: String): CloudResult<ReferralRedeem> = call {
        val body = JSONObject().put("p_code", code)
        val o = JSONArray(post("/rest/v1/rpc/referral_redeem", body, token = session.accessToken)).getJSONObject(0)
        CloudResult.Ok(ReferralRedeem(o.optString("status"), o.optString("inviter_name")))
    }

    actual suspend fun referralSettle(session: Session, matchId: String): CloudResult<ReferralSettle> = call {
        val body = JSONObject().put("p_match_id", matchId)
        val o = JSONArray(post("/rest/v1/rpc/referral_settle", body, token = session.accessToken)).getJSONObject(0)
        CloudResult.Ok(ReferralSettle(o.optString("status"), o.optInt("doubloons", 0), o.optInt("balance", 0)))
    }

    actual suspend fun referralStatus(session: Session): CloudResult<List<ReferralInvite>> = call {
        val arr = JSONArray(post("/rest/v1/rpc/referral_status", JSONObject(), token = session.accessToken))
        CloudResult.Ok((0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            ReferralInvite(o.optString("invitee_name"), o.optString("state"), o.optInt("amount", 0), o.optBoolean("unseen", false))
        })
    }

    actual suspend fun referralAck(session: Session): CloudResult<Unit> = call {
        post("/rest/v1/rpc/referral_ack", JSONObject(), token = session.accessToken)
        CloudResult.Ok(Unit)
    }

    actual suspend fun weeklyStatus(session: Session): CloudResult<WeeklyStatus?> = call {
        val arr = JSONArray(post("/rest/v1/rpc/weekly_status", JSONObject(), token = session.accessToken))
        if (arr.length() == 0) {
            CloudResult.Ok(null)
        } else {
            val o = arr.getJSONObject(0)
            CloudResult.Ok(
                WeeklyStatus(
                    week = o.optString("week"),
                    mission = o.optString("mission"),
                    target = o.optInt("target", 1),
                    progress = o.optInt("progress", 0),
                    claimed = o.optBoolean("claimed", false),
                    doubloons = o.optInt("doubloons", 0),
                    miles = o.optInt("miles", 0),
                    resetsInSeconds = o.optInt("resets_in_seconds", 0)
                )
            )
        }
    }

    actual suspend fun claimWeekly(session: Session): CloudResult<WeeklyClaim> = call {
        val o = JSONArray(post("/rest/v1/rpc/claim_weekly", JSONObject(), token = session.accessToken)).getJSONObject(0)
        CloudResult.Ok(
            WeeklyClaim(
                status = o.optString("status"),
                doubloons = o.optInt("doubloons", 0),
                miles = o.optInt("miles", 0),
                balance = o.optInt("balance", 0)
            )
        )
    }

    // ------------------------------------------------------------------ segurança entre jogadores (#58)

    actual suspend fun setUsername(session: Session, name: String): CloudResult<String> = call {
        val body = JSONObject().put("p_name", name)
        CloudResult.Ok(post("/rest/v1/rpc/set_username", body, token = session.accessToken).trim().trim('"'))
    }

    actual suspend fun blockPlayer(session: Session, userId: String): CloudResult<String> = call {
        val body = JSONObject().put("p_user", userId)
        CloudResult.Ok(post("/rest/v1/rpc/block_player", body, token = session.accessToken).trim().trim('"'))
    }

    actual suspend fun unblockPlayer(session: Session, userId: String): CloudResult<String> = call {
        val body = JSONObject().put("p_user", userId)
        CloudResult.Ok(post("/rest/v1/rpc/unblock_player", body, token = session.accessToken).trim().trim('"'))
    }

    actual suspend fun myBlocks(session: Session): CloudResult<List<BlockedPlayer>> = call {
        val arr = JSONArray(post("/rest/v1/rpc/my_blocks", JSONObject(), token = session.accessToken))
        CloudResult.Ok((0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            BlockedPlayer(o.optString("user_id"), o.optString("username"), o.optString("avatar"))
        })
    }

    actual suspend fun reportPlayer(
        session: Session,
        userId: String,
        reason: String,
        context: String,
        matchId: String?
    ): CloudResult<String> = call {
        val body = JSONObject().put("p_user", userId).put("p_reason", reason).put("p_context", context)
        if (matchId != null) body.put("p_match", matchId)
        CloudResult.Ok(post("/rest/v1/rpc/report_player", body, token = session.accessToken).trim().trim('"'))
    }

    actual suspend fun myNameReset(session: Session): CloudResult<Boolean> = call {
        val arr = JSONArray(post("/rest/v1/rpc/my_name_reset", JSONObject(), token = session.accessToken))
        CloudResult.Ok(arr.length() > 0)
    }

    actual suspend fun nameResetAck(session: Session): CloudResult<Unit> = call {
        post("/rest/v1/rpc/name_reset_ack", JSONObject(), token = session.accessToken)
        CloudResult.Ok(Unit)
    }

    actual suspend fun rpcRows(
        session: Session,
        fn: String,
        body: Map<String, Any?>
    ): CloudResult<List<Map<String, Any?>>> = call {
        val json = JSONObject()
        body.forEach { (k, v) -> json.put(k, v ?: JSONObject.NULL) }
        val raw = post("/rest/v1/rpc/$fn", json, token = session.accessToken).trim()
        val arr = if (raw.startsWith("[")) JSONArray(raw) else JSONArray()
        CloudResult.Ok((0 until arr.length()).mapNotNull { i -> (plainOf(arr.get(i)) as? Map<*, *>)?.toStringKeys() })
    }

    /** JSON do org.json em tipos do Kotlin (NULL vira nulo; objeto vira mapa; array vira lista). */
    private fun plainOf(v: Any?): Any? = when (v) {
        null, JSONObject.NULL -> null
        is JSONObject -> v.keys().asSequence().associateWith { plainOf(v.opt(it)) }
        is JSONArray -> (0 until v.length()).map { plainOf(v.opt(it)) }
        else -> v
    }

    private fun Map<*, *>.toStringKeys(): Map<String, Any?> = entries.associate { (k, v) -> k.toString() to v }

    actual suspend fun claimDailyChallenge(session: Session, mission: String, progress: Int): CloudResult<Int> = call {
        val body = JSONObject().put("p_mission", mission).put("p_progress", progress)
        val o = JSONArray(post("/rest/v1/rpc/claim_daily_challenge", body, token = session.accessToken)).getJSONObject(0)
        CloudResult.Ok(o.optInt("doubloons", 0))
    }

    // anúncio premiado (#29): o servidor decide; o Google confirma pela Edge ads-reward
    actual suspend fun adsStatus(session: Session, platform: String): CloudResult<AdsStatus> = call {
        val json = post("/rest/v1/rpc/ads_status", JSONObject().put("p_platform", platform), token = session.accessToken)
        val o = JSONArray(json).getJSONObject(0)
        CloudResult.Ok(
            AdsStatus(
                enabled = o.optBoolean("enabled", false),
                testAds = o.optBoolean("test_ads", true),
                winCan = o.optBoolean("win_can", false),
                winCap = o.optInt("win_cap", 0),
                checkinCan = o.optBoolean("checkin_can", false),
                checkinAmount = o.optInt("checkin_amount", 0),
                challengeCan = o.optBoolean("challenge_can", false),
                challengeAmount = o.optInt("challenge_amount", 0),
                mileCan = o.optBoolean("mile_can", false),
                mileAmount = o.optInt("mile_amount", 0),
                mileLimit = o.optBoolean("mile_limit", false)
            )
        )
    }

    actual suspend fun adRewardStart(session: Session, place: String, ref: String?, amount: Int?): CloudResult<AdStart> = call {
        val body = JSONObject().put("p_place", place)
        if (ref != null) body.put("p_ref", ref)
        if (amount != null) body.put("p_amount", amount)
        val o = JSONArray(post("/rest/v1/rpc/ad_reward_start", body, token = session.accessToken)).getJSONObject(0)
        CloudResult.Ok(AdStart(o.optString("status", "off"), o.stringOrNull("vale"), o.optInt("amount", 0)))
    }

    actual suspend fun adRewardReport(session: Session, vale: String, outcome: String): CloudResult<Unit> = call {
        val body = JSONObject().put("p_vale", vale).put("p_outcome", outcome)
        post("/rest/v1/rpc/ad_reward_report", body, token = session.accessToken)
        CloudResult.Ok(Unit)
    }

    actual suspend fun adRewardStatus(session: Session, vale: String): CloudResult<AdValeStatus> = call {
        val body = JSONObject().put("p_vale", vale)
        val o = JSONArray(post("/rest/v1/rpc/ad_reward_status", body, token = session.accessToken)).getJSONObject(0)
        CloudResult.Ok(AdValeStatus(o.optString("status", "unknown"), o.optInt("amount", 0)))
    }

    actual suspend fun milesStatus(session: Session): CloudResult<MilesStatus> = call {
        val json = post("/rest/v1/rpc/miles_status", JSONObject(), token = session.accessToken)
        val o = JSONArray(json).getJSONObject(0)
        CloudResult.Ok(
            MilesStatus(
                miles = o.optInt("miles", 0),
                daily = o.optInt("daily", 10),
                cap = o.optInt("cap", 50),
                resetsInSeconds = o.optInt("resets_in_seconds", 0),
                packSize = o.optInt("pack_size", 5),
                packPrice = o.optInt("pack_price", 100),
                rankedWin = o.optInt("ranked_win", 5),
                casualWin = o.optInt("casual_win", 1)
            )
        )
    }

    actual suspend fun spendMile(session: Session, matchId: String): CloudResult<Int> =
        milesCall("spend_mile", JSONObject().put("p_match_id", matchId), session)

    actual suspend fun awardWinMiles(session: Session, matchId: String): CloudResult<Int> =
        milesCall("award_win_miles_any", JSONObject().put("p_match_id", matchId), session)

    actual suspend fun buyMiles(session: Session, packs: Int): CloudResult<Int> =
        milesCall("buy_miles", JSONObject().put("p_packs", packs), session)

    actual suspend fun seasonPassStatus(session: Session): CloudResult<SeasonPassStatus> = call {
        val json = post("/rest/v1/rpc/season_pass_status", JSONObject(), token = session.accessToken)
        val o = JSONArray(json).getJSONObject(0)
        CloudResult.Ok(
            SeasonPassStatus(
                seasonKey = o.optString("season_key"),
                seasonName = o.optString("season_name"),
                tier = o.stringOrNull("tier"),
                entryPrice = o.optInt("entry_price", 1200),
                upgradePrice = o.optInt("upgrade_price", 1600),
                passDoubloons = o.optInt("pass_doubloons", 500),
                passMiles = o.optInt("pass_miles", 20)
            )
        )
    }

    actual suspend fun joinSeason(session: Session, tier: String): CloudResult<SeasonJoin> = call {
        val json = post("/rest/v1/rpc/join_season", JSONObject().put("p_tier", tier), token = session.accessToken)
        val o = JSONArray(json).getJSONObject(0)
        CloudResult.Ok(
            SeasonJoin(
                tier = o.optString("tier", tier),
                milesBonus = o.optInt("miles_bonus", 0),
                price = o.optInt("price", 0),
                miles = o.optInt("miles", 0)
            )
        )
    }

    actual suspend fun claimSeasonEnd(session: Session): CloudResult<SeasonEnd?> = call {
        val json = post("/rest/v1/rpc/claim_season_end", JSONObject(), token = session.accessToken)
        val arr = JSONArray(json)
        CloudResult.Ok(
            if (arr.length() == 0) null else arr.getJSONObject(0).let { o ->
                SeasonEnd(
                    seasonKey = o.optString("season_key"),
                    seasonName = o.optString("season_name"),
                    position = o.optInt("placement", 0),
                    totalPlayers = o.optInt("total_players", 0),
                    points = o.optInt("points", 0),
                    matches = o.optInt("matches", 0),
                    wins = o.optInt("wins", 0),
                    doubloons = o.optInt("doubloons", 0),
                    miles = o.optInt("miles", 0)
                )
            }
        )
    }

    /** As três funções de milhas devolvem uma linha só, com o saldo em `miles`. */
    private suspend fun milesCall(fn: String, body: JSONObject, session: Session): CloudResult<Int> = call {
        val json = post("/rest/v1/rpc/" + fn, body, token = session.accessToken)
        val arr = JSONArray(json)
        CloudResult.Ok(if (arr.length() == 0) 0 else arr.getJSONObject(0).optInt("miles", 0))
    }

    private fun feedbackOf(o: JSONObject): FeedbackUpdate = FeedbackUpdate(
        id = o.getString("id"),
        kind = o.optString("kind"),
        status = o.optString("status"),
        rewardCredits = o.optInt("reward_credits", 0),
        rewardAbilityCode = o.stringOrNull("reward_ability"),
        rewardCharges = o.optInt("reward_charges", 0),
        reviewNote = o.stringOrNull("review_note")
    )

    actual suspend fun myBadges(session: Session): CloudResult<List<UserBadge>> = call {
        val json = get(
            "/rest/v1/user_badges?user_id=eq.${session.userId}&select=badge_code,earned_at",
            session.accessToken
        )
        val arr = JSONArray(json)
        val list = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            UserBadge(code = o.getString("badge_code"), earnedAt = o.optString("earned_at"))
        }
        CloudResult.Ok(list)
    }

    // optString devolve "" tanto para campo ausente quanto para JSON null — para os
    // campos que fazem diferença (nulo é "ninguém entrou ainda"), checa com isNull
    private fun JSONObject.stringOrNull(key: String): String? =
        if (isNull(key)) null else optString(key).ifBlank { null }

    private fun matchOf(o: JSONObject): OnlineMatch = OnlineMatch(
        id = o.getString("id"),
        hostId = o.getString("host_id"),
        guestId = o.stringOrNull("guest_id"),
        hostName = o.optString("host_name"),
        guestName = o.stringOrNull("guest_name"),
        mode = o.optString("mode", "CLASSIC"),
        status = o.optString("status", "waiting"),
        isQuickMatch = o.optBoolean("is_quick_match", false),
        inviteCode = o.stringOrNull("invite_code"),
        invitedId = o.stringOrNull("invited_id"),
        ranked = o.optBoolean("ranked", false)
    )

    private fun friendshipOf(o: JSONObject): Friendship = Friendship(
        id = o.getString("id"),
        requesterId = o.getString("requester_id"),
        addresseeId = o.getString("addressee_id"),
        requesterUsername = o.optString("requester_username"),
        addresseeUsername = o.optString("addressee_username"),
        status = o.optString("status", "pending")
    )

    // ------------------------------------------------------------------ HTTP

    /** Sessão vencida: quem chamou renova o token e repete. */
    private class SessionExpired : Exception("Sessão expirada.")

    private suspend fun <T> call(block: suspend () -> CloudResult<T>): CloudResult<T> =
        withContext(Dispatchers.IO) {
            if (!SupabaseConfig.isConfigured) {
                return@withContext CloudResult.Fail("Servidor do jogo ainda não configurado.")
            }
            runCatching { block() }.getOrElse { e ->
                if (e is SessionExpired) {
                    CloudResult.Fail(e.message.orEmpty(), expired = true)
                } else {
                    CloudResult.Fail(readable(e), usernameTaken = isUsernameTaken(e.message), network = e is java.io.IOException)
                }
            }
        }

    private fun readable(e: Throwable): String {
        val raw = e.message ?: "Falha de conexão."
        return when {
            "Invalid login credentials" in raw -> "E-mail ou senha incorretos."
            "User already registered" in raw -> "Esse e-mail já tem conta. Faça login."
            "Password should be" in raw -> "A senha precisa de pelo menos 6 caracteres."
            "same_password" in raw || "should be different" in raw ->
                "A nova senha precisa ser diferente da atual."
            "rate limit" in raw.lowercase() -> "Muitas tentativas. Espere um pouco e tente de novo."
            "duplicate key" in raw && "username" in raw -> "Esse nome de usuário já está em uso."
            "Unable to validate email" in raw || "invalid format" in raw -> "E-mail inválido."
            raw.length > 120 -> "Não consegui falar com o servidor do jogo."
            else -> raw
        }
    }

    private fun post(
        path: String,
        body: JSONObject,
        token: String?,
        prefer: String? = null
    ): String {
        val conn = open(path, "POST", token, prefer)
        conn.doOutput = true
        conn.outputStream.use { it.write(body.toString().toByteArray()) }
        return read(conn)
    }

    private fun get(path: String, token: String): String = read(open(path, "GET", token, null))

    private fun delete(path: String, token: String): String = read(open(path, "DELETE", token, null))

    private fun put(path: String, body: JSONObject, token: String): String {
        val conn = open(path, "PUT", token, null)
        conn.doOutput = true
        conn.outputStream.use { it.write(body.toString().toByteArray()) }
        return read(conn)
    }

    private fun open(
        path: String,
        method: String,
        token: String?,
        prefer: String?
    ): HttpURLConnection {
        val conn = URL(SupabaseConfig.URL.trimEnd('/') + path).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        conn.setRequestProperty("apikey", SupabaseConfig.ANON_KEY)
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("Authorization", "Bearer ${token ?: SupabaseConfig.ANON_KEY}")
        prefer?.let { conn.setRequestProperty("Prefer", it) }
        return conn
    }

    private fun read(conn: HttpURLConnection): String {
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
        // o token do Supabase vive uma hora; 401 aqui quer dizer "renove e tente de novo"
        if (code == 401 && "Invalid login credentials" !in text) throw SessionExpired()
        if (code !in 200..299) {
            val message = runCatching {
                val o = JSONObject(text)
                o.optString("msg").ifBlank {
                    o.optString("error_description").ifBlank {
                        o.optString("message").ifBlank { o.optString("error") }
                    }
                }
            }.getOrNull().orEmpty()
            throw IllegalStateException(message.ifBlank { "HTTP $code" })
        }
        return text
    }

    private fun sessionOf(raw: String, fallbackName: String): Session? {
        val o = JSONObject(raw)
        val token = o.optString("access_token")
        if (token.isBlank()) return null
        val user = o.optJSONObject("user") ?: return null
        val meta = user.optJSONObject("user_metadata")
        // login social (Google) não manda "username" — usa o nome de conta dele
        val name = meta?.optString("username").orEmpty()
            .ifBlank { meta?.optString("full_name").orEmpty() }
            .ifBlank { meta?.optString("name").orEmpty() }
            .ifBlank { fallbackName }
        return Session(
            userId = user.optString("id"),
            email = user.optString("email"),
            username = name,
            accessToken = token,
            refreshToken = o.optString("refresh_token")
        )
    }
}

/** Bandeira (#124): o código, ou nulo quando ausente, nulo no JSON ou vazio. */
private fun JSONObject.optCountry(): String? =
    if (isNull("country_code")) null else optString("country_code", "").ifBlank { null }
