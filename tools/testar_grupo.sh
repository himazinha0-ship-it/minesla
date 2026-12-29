#!/usr/bin/env bash
# Abre dois jogos ligados pela rede e passa pelo roteiro do grupo de amigos (PartySmoke). Uso: tools/testar_grupo.sh
# As imagens saem em runs/grupo-ana/screenshots e runs/grupo-bia/screenshots. Sem monitor, precisa do xvfb.
set -u
cd "$(dirname "$0")/.."
./gradlew -q gametestClasses || exit 1
abrir() {
    mkdir -p "runs/grupo-$1"
    printf 'lang:pt_br\nrenderDistance:6\nsimulationDistance:6\nguiScale:2\nmaxFps:30\ntutorialStep:none\npauseOnLostFocus:false\nonboardAccessibility:false\nsoundCategory_master:0.0\njoinedFirstServer:true\nskipMultiplayerWarning:true\n' > "runs/grupo-$1/options.txt"
    xvfb-run -a -s '-screen 0 1280x720x24' ./gradlew runSmokeClient "-Proteiro=grupo:$2" "-Ppasta=runs/grupo-$1" "-Pnome=$3" > "runs/grupo-$1.log" 2>&1
}
mkdir -p runs
abrir ana anfitriao Ana &
abrir bia amigo Bia &
wait
grep -h '\[grupo\]' runs/grupo-ana.log runs/grupo-bia.log | sed 's/.*\[grupo\]/[grupo]/'
! grep -q 'FALHOU' runs/grupo-ana.log runs/grupo-bia.log && grep -q 'FIM anfitriao' runs/grupo-ana.log && grep -q 'FIM amigo' runs/grupo-bia.log
