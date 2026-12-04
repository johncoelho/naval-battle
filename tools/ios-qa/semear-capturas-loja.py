#!/usr/bin/env python3
"""Prepara o app no simulador para as capturas da App Store (modo capturas-loja do ios-qa.yml, #192).

Grava no NSUserDefaults do app (o .plist do contêiner de dados), ANTES da primeira abertura, só o que deixa o
convidado direto no menu, no idioma pedido, sem mandar contador anônimo ao banco:
- `lang` = en | es (o idioma gravado manda sobre o do aparelho: Profile.loadLangCode);
- `welcome_done` e `guided_done` = 1 (sem boas-vindas e sem partida guiada);
- `funnel_open_first`, `funnel_open_welcome`, `funnel_open_login`, `funnel_open_guest_match` = 1 (etapas do #186 já
  "enviadas": o OpenFunnel não manda nada) e `funnel_device_internal` = 1 (se algo escapar, conta como interno).
Nunca grava conta: sem `uid`, `email`, `token` ou `refresh`, e recusa um plist que já tenha alguma dessas chaves.
Sem rede, sem segredo. Uso: semear-capturas-loja.py <caminho do .plist do app> <en|es>   (simulador desligado).
"""
import os
import plistlib
import sys

CONTA = ("uid", "email", "token", "refresh")


def main() -> int:
    if len(sys.argv) != 3 or sys.argv[2] not in ("en", "es"):
        print("uso: semear-capturas-loja.py <plist do app> <en|es>")
        return 2
    path, lang = sys.argv[1], sys.argv[2]
    prefs = {}
    if os.path.exists(path):
        with open(path, "rb") as f:
            prefs = plistlib.load(f)
    achadas = [k for k in CONTA if k in prefs]
    if achadas:
        print("o plist já tem chave de conta, instalação não está limpa:", achadas)
        return 1
    prefs.update({
        "lang": lang,
        "welcome_done": 1,
        "guided_done": 1,
        "funnel_open_first": 1,
        "funnel_open_welcome": 1,
        "funnel_open_login": 1,
        "funnel_open_guest_match": 1,
        "funnel_device_internal": 1,
    })
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        plistlib.dump(prefs, f, fmt=plistlib.FMT_BINARY)
    print("semeado; chaves no plist:", sorted(prefs.keys()))
    return 0


if __name__ == "__main__":
    sys.exit(main())
