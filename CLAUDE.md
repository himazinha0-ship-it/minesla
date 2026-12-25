# Minesla RPG

Mod de RPG para Minecraft Java 1.21.1, NeoForge 21.1 e Java 21. Mod id `minesla`, pacote `dev.minesla.rpg`.
O nome "Minesla RPG" é provisório. Textos para o jogador e documentação são em português do Brasil.

## Comandos

- `./gradlew build`: compila. O jar sai em `build/libs/`.
- `./gradlew runClient`: abre o jogo com o mod.
- `./gradlew runGameTestServer`: roda os testes automáticos dentro do jogo e fecha.
- `./gradlew runSmokeClient`: abre o jogo, cria um mundo, passa pelas telas e salva imagens em
  `runs/smoke/screenshots`. Sem monitor, use `xvfb-run -a -s '-screen 0 1280x720x24'` na frente.
  Para imagens em português, `runs/smoke/options.txt` precisa de `lang:pt_br`.
- `python3 tools/gerar_texturas.py`: recria as texturas. Edite o script, não os PNGs.

## Como trabalhamos

- Fases: 1) status e níveis 2) combate 3) itens e magias 4) dungeons e bosses 5) documentação.
- Uma fase só começa depois que o Ever testar e aprovar a anterior.
- Cada fase tem um pull request e entra na `main` como um único commit (squash).
- O branch `downloads/djinns-1.21.1` é outro mod (Fabric) e não deve ser alterado.

## Decisões

- **Servidor manda.** O cliente só pede; toda regra é conferida no servidor. `StatService` é o único lugar que
  altera o progresso de um jogador.
- **Progresso:** `PlayerStats` é imutável e fica em um data attachment salvo, mantido na morte e sincronizado
  só com o dono. Os pontos livres são calculados (nível, bônus e gastos), nunca guardados.
- **Números:** nível máximo 100, 2 pontos por nível, 50 por atributo. Não dá para maximizar tudo, de propósito.
  XP para o próximo nível: `25 + 5n + 3n²/20`.
- **5 corações:** modificador de -10 na vida máxima. Os modificadores são permanentes porque o jogo carrega a
  vida salva antes do evento de login; com modificadores temporários ela seria cortada.
- **Defesa** reduz o dano antes da armadura e não vale para vazio e `/kill`.
- **XP de RPG** é separado do vanilla. Mobs: metade da vida mais o ataque (pacíficos valem um quinto).
  Minérios: data map `data/minesla/data_maps/block/mining_xp.json`; sem XP se o próprio bloco cair, o que
  impede recolocar e minerar de novo com toque suave.
- **Magia e Vigor** já mudam `max_mana`, `spell_power` e `max_energy`, que passam a ser usados nas fases 3 e 2.
- **Testes** ficam em `src/gametest`, um mod separado que não entra no jar.
- **Bibliotecas** a partir da fase 2: GeckoLib 4.9 e Player Animation Library (ambas com versão NeoForge 1.21.1).
- Licença ainda não escolhida pelo Ever; por enquanto "All Rights Reserved" no `neoforge.mods.toml`.
