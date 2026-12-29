# Minesla: Swords, Legends & Arcana

Mod de RPG para Minecraft Java 1.21.1, NeoForge 21.1 e Java 21. Mod id `minesla`, pacote `dev.minesla.rpg`.
O nome oficial (Ever, 25/12/2026) aparece para o jogador; o mod id não muda. Textos para o jogador e documentação são em português do Brasil.

## Comandos

- `./gradlew build`: compila. O jar sai em `build/libs/`.
- `./gradlew runClient`: abre o jogo com o mod.
- `./gradlew runGameTestServer`: roda os testes automáticos dentro do jogo e fecha. `"-Ptestes=<regex>"` roda só os que combinam com o nome.
- `./gradlew runSmokeClient`: abre o jogo, cria um mundo, passa pelas telas e salva imagens em
  `runs/smoke/screenshots`. Sem monitor, use `xvfb-run -a -s '-screen 0 1280x720x24'` na frente.
  Com `-Proteiro=combate`, passa por todos os golpes e habilidades, com uma câmera de lado.
  `-Proteiro=mobs` (ou `mobs:arcane_tower`) mostra os golpes dos mobs; `-Proteiro=salas`, uma sala trancada de cada dungeon em um mundo
  normal; `-Proteiro=velocidade` mede blocos por segundo (`velocidade:mundo`, em terreno novo); `-Proteiro=mochilas`, as mochilas e as abas do criativo;
  `-Proteiro=nevaria` (ou `nevaria:mobs`, `nevaria:itens`), os bichos e itens de Nevária; `trovalia` (e `:mobs`, `:itens`), os de Trovália.
  `-Proteiro=solaria` (ou `solaria:fila`, `solaria:golpes`, `solaria:itens`), os de Solária.
  `-Proteiro=umbralia` (ou `:mobs`, `:itens`, `:escondidos`), os de Umbrália; `estelaria` (e `:mobs`, `:golpes`, `:itens`), os de Estelária.
  `-Proteiro=cindaria` (ou `:fila`, `:lava`, `:golpes`, `:itens`), os de Cindária.
  `-Proteiro=batalha:golpes` (ou `:cenas`, `:luta`, `:arma`), a batalha final; `reino:festival` (ou `:jogos`, `:<país>`), os festivais.
  `-Proteiro=missao` (ou `missao:<tema>`, `missao:fuga:<tema>`), as dungeons das missões; `bosses:missao`, os 12 bosses e armas delas.
  `-Proteiro=barras` mostra os corações em cada cor e a vida dos mobs e bosses; `dano`, os números de dano e o texto dos conjuntos. `-Proteiro=itens` mostra conjuntos e armas; `-Proteiro=magias`, as 24 magias; `-Proteiro=bosses` (ou `bosses:tomb_king`), os
  golpes dos bosses; `-Proteiro=dungeons` (ou `dungeons:infernal_forge`), as 12 estruturas em um mundo normal; `-Proteiro=parry` mede quadros e ticks
  (linhas `[tempo]` e `[lento]` na saída; para medir sem limite, `maxFps:260` e `enableVsync:false` no `options.txt`). `-Ppasta=runs/outra` permite rodar dois ao mesmo tempo.
  Para imagens em português, `runs/smoke/options.txt` precisa de `lang:pt_br`.
- `python3 tools/gerar_texturas.py`: recria as texturas. Edite o script, não os PNGs.
- `python3 tools/gerar_animacoes.py`: recria as animações do jogador. Edite o script, não o JSON.

- `python3 tools/gerar_itens.py`, `gerar_armaduras.py`, `gerar_icones.py`: modelos 3D, texturas e ícones. As tabelas de
  materiais e nomes estão em `tools/conteudo.py`; o motor de modelos, em `tools/modelagem.py`.
- `python3 tools/gerar_chefes.py`: modelos e animações dos bosses e modelos das armas deles.
- `python3 tools/gerar_mobs.py`: modelos, animações e ovos dos mobs das dungeons.
- `python3 tools/gerar_bichos.py`: modelos, animações e ovos dos animais e monstros dos reinos.
- `python3 tools/gerar_reinos.py`: biomas, lojas, missões e textos dos reinos (`textos_reinos.py`). Rode depois de `gerar_dados.py`.
- `python3 tools/gerar_moradores.py`: aparências dos moradores e a carruagem. `-Proteiro=reino:vida` (e `:ruas`, `:missoes`, `:cidades`, `:biomas`, `:predios`, `:peso`, `:corte`, `:gente`, `:estrada`, `:cacadores`)
  mostra os reinos; com o país no fim (`reino:biomas:solaria`), mostra os de lá.
- `python3 tools/decoracao.py` e, depois, `baus.py`: blocos decorativos e baús das dungeons. Rode os dois (e `utilidades.py`) sempre que rodar `gerar_dados.py` ou `gerar_reinos.py`, que recriam
  tags e textos. `-Proteiro=decoracao` (ou `:reinos`, `:comuns`, `:uso`, `:baus`) mostra as peças; `reino:moveis`, as cidades mobiliadas; `reino:casas`, as casas; `reino:placas`, as placas e o Atlas de perto; `reino:guilda` e `reino:castelo`, a sede da guilda e o castelo.
- `python3 tools/utilidades.py`: itens utilitários, chave, trancas e venda na guilda. Rode depois de `baus.py`. `-Proteiro=reino:roubo`, `reino:rotina` e `reino:lojas` mostram.
- `python3 tools/pesca.py`: peixes, pratos, isca, ícones da barra, receitas, preços e textos da pesca. Rode por último, depois de `mochilas.py`. `-Proteiro=pesca` joga e mostra.
- `python3 tools/montarias.py`: modelos, animações, ovos, comidas e textos das montarias. Rode depois de `mochilas.py`. `-Proteiro=montarias:modelos` mostra as formas, `montarias:luta`, os golpes e o
  estábulo, e `montarias:mundo` mede a velocidade nos reinos.
- `python3 tools/grupo.py`: textos do grupo. Rode depois de `gerar_dados.py` e `gerar_reinos.py`. `tools/testar_grupo.sh` abre dois jogos ligados pela rede e joga em grupo de verdade (`PartySmoke`).
- `python3 tools/gerar_dados.py`: receitas, saques, tags, minérios no mundo e textos dos itens. Um minério novo entra em
  `conteudo.py` e em `OreMaterial`, com o mesmo id.

- `python3 tools/bestiario.py`: páginas, fraquezas e textos do Bestiário. Rode por último. `-Proteiro=bestiario` mostra uma página se escrevendo; `bestiario:todas`, todas.

## Como trabalhamos

- Fases: 1) status e níveis 2) combate 3) itens e magias 4) dungeons e bosses 5) documentação 6) mod de otimização, separado
  7) Nevária 8) Trovália, Solária e Umbrália 9) reputação e aventureiros 10) Cindária e Estelária. O andamento está em `docs/progresso.md`.
- Uma fase só começa depois que o Ever testar e aprovar a anterior.
- Cada fase tem um pull request e entra na `main` como um único commit (squash).
- Documentação: `docs/guia.md` é para o jogador e `docs/tecnico.md` é para quem mexe no código. Mudou um número, receita, nome ou
  tecla, mude o guia no mesmo commit. O README só apresenta o mod e aponta para eles.
- O branch `downloads/djinns-1.21.1` é outro mod (Fabric) e não deve ser alterado.

## Decisões

- **Servidor manda.** O cliente só pede; toda regra é conferida no servidor. `StatService` é o único lugar que
  altera o progresso de um jogador.
- **Progresso:** `PlayerStats` é imutável e fica em um data attachment salvo, mantido na morte e sincronizado
  só com o dono. Os pontos livres são calculados (nível, bônus e gastos), nunca guardados.
- **Números (pedido do Ever em 25/12/2026):** nível máximo 300, 2 pontos por nível, 150 por atributo. O máximo
  de tudo é +500% (6x o original); Vida dá +120 corações (dobrada em 26/12), chegando a 125. São 598 pontos para 900 vagas:
  não dá para maximizar tudo, de propósito. XP para o próximo nível: `25 + 5n`.
- **Destreza** também encurta a invulnerabilidade do alvo após um golpe do jogador. Sem isso, o jogo aceitaria só
  2 golpes por segundo e o atributo pararia de fazer efeito cedo.
- **Velocidade (pedido do Ever em 25/12/2026):** a Destreza também dá até +300% de `MOVEMENT_SPEED`. `SpeedService` segura o total com um
  modificador negativo, recalculado a cada tick: 4x para tudo somado, 2x a 48 blocos de algo na tag `c:bosses`, e menos se faltar terreno
  à frente. A tecla `J` e o terreno só seguram a parte da Destreza. Bônus novos de velocidade entram no mesmo limite sem mudar nada aqui.
- **Vida na tela (pedido do Ever em 26/12/2026):** `HeartRow` desenha uma fileira de 10 corações, uma cor por camada, no lugar de
  `Gui.renderHearts` (`GuiMixin`); quando piscar continua com o jogo, e `leftHeight` é corrigido para a armadura não subir. `HealthBars` escreve
  a vida dos mobs, feridos ou na mira, e a dos bosses na barra de boss, achando o dono pelo nome. Não mostra quem está escondido (`Wild.isHidden`).
- **5 corações:** modificador de -10 na vida máxima. Os modificadores são permanentes porque o jogo carrega a
  vida salva antes do evento de login; com modificadores temporários ela seria cortada.
- **Defesa** é resistência: o dano é dividido por 1 + resistência, então +500% deixa passar um sexto (-83%).
  Age antes da armadura e não vale para vazio e `/kill`.
- **XP de RPG** é separado do vanilla. Mobs: metade da vida mais o ataque (pacíficos valem um quinto).
  Minérios: data map `data/minesla/data_maps/block/mining_xp.json`; sem XP se o próprio bloco cair, o que
  impede recolocar e minerar de novo com toque suave.
- **Magia e Vigor** já mudam `max_mana`, `spell_power` e `max_energy`, que passam a ser usados nas fases 3 e 2.
- **Combate:** `CombatService` decide roll, parry e habilidades no servidor e avisa os clientes por
  `CombatActionPayload`. O cliente só anima e, no roll, move o próprio jogador depois dessa confirmação.
- **Energia** não é salva nem enviada a cada tick: `CombatStatus` guarda o último gasto e o valor atual é calculado.
  Regenera do zero ao máximo em 6 s, após 1 s de pausa. Custos: roll 25, parry 15, habilidades 20 a 60. Criativo não gasta.
- **Duas armas:** `OffhandCombat` troca as armas de mão só durante o golpe, para reaproveitar o ataque vanilla. A mão
  secundária causa 25% menos dano e a invulnerabilidade do alvo é contada separadamente para ela.
- **Parry:** 6 ticks perfeitos (anula e atordoa por 2 s; chefes, 0,75 s) e mais 8 que cortam o dano pela metade. Só pela frente.
  Um parry anula e atordoa todos que baterem na janela, mas devolve a energia e toca os efeitos uma vez só.
- **Atordoado** usa um mixin em `LivingEntity.isImmobile`, porque desligar a IA (`NoAi`) também desligaria a gravidade
  e poderia ficar salvo no mob.
- **Habilidades** são ligadas às armas por tags de item (`minesla:skill/<nome>`), então as armas da fase 3 só precisam
  entrar em uma tag ou criar uma nova habilidade em `WeaponSkill`. O dano sai de `ATTACK_DAMAGE`, já com a Força.
- **Blocos:** toda quebra passa por `TerrainBreaker`. Ficam de fora blocos com conteúdo, dureza acima de 3, a tag
  `minesla:skill_immune` (minérios inclusive) e terreno protegido por outros mods. A regra `mineslaSkillsBreakBlocks` desliga tudo.
- **Armas da fase 3** não estão em `minecraft:swords`, porque essa tag dá o Redemoinho. Os encantamentos vêm das tags
  `enchantable/*`, que apontam para `minesla:weapons`.
- **Armaduras:** um `ArmorMaterial` por minério e foco (`GearFocus`). O modelo é do GeckoLib e o caminho sai do id. O bônus de
  conjunto (`ArmorSet`) é permanente pelo mesmo motivo dos 5 corações.
- **Bônus de armadura (pedido do Ever em 26/12/2026):** cada peça tem o seu (`ArmorSet.piece`), 2 do mesmo conjunto dão um médio e 4 dão outro mais um
  `SetPower`; 2+2 somam. Porcentagens usam `ADD_MULTIPLIED_BASE`. `minesla:damage_cut` age depois da Defesa e da armadura e, com tudo, nunca passa de
  50%. Título nunca dá Defesa. Chance e dano crítico não entram em arma nem armadura, só o crítico garantido da Vazionita.
- **Equilíbrio (pedido do Ever em 26/12/2026):** bosses com o triplo da vida e sem limite por golpe (`ModAttributes.liftHealthLimit` sobe o teto de 1.024
  do jogo); armas de boss acima das feitas. `BalanceTests` luta de verdade e
  escreve as linhas `[balanco]`. `DuelRules` corta pela metade o dano entre jogadores, aventureiros e procurados (`danoEmDuelos`).
- **Números de dano:** `DamageReport` soma o dano real de cada jogador por alvo e manda um pacote por tick; `DamageNumbers` desenha. Só aparência.
- **Troca de foco:** `smithing_transform` com molde vazio (`[]`). O jogo aceita, e a peça mantém encantamentos.
- **Mana** segue o modelo da energia (`ManaStatus`): só o último gasto é guardado. Enche em 30 s, após 0,5 s de pausa.
- **Animações do jogador:** as poses de `gerar_animacoes.py` viram uma curva única por osso; não escreva `easing`. `BodyFlow` emenda uma animação na outra,
  devolve as pernas a quem anda, inclina o golpe para a mira e, em primeira pessoa, mantém os braços à frente dos olhos. A sequência de cada arma está em
  `CombatAnimations.combo` e é só aparência. `-Proteiro=golpes` (ou `golpes:eu`, em primeira pessoa) mostra todas. `-Pjfr=arquivo.jfr` grava um perfil.
- **Magias:** `Spell` lista custo, recarga e gesto. `SpellEffects` roda durante a conjuração (é um `SkillCast`), `SpellProjectile` voa
  e `SpellZone` fica no mundo. Dano = base x Magia x poder do cajado, com o tipo `minesla:spell`, sem empurrão automático.
- **Efeitos visuais** usam `Glow` (formas de luz), sem texturas. Feixes instantâneos vão por `BeamPayload`.
- **Bosses:** `BossMoves` lista os golpes; os ticks de impacto acompanham `gerar_chefes.py`. O dano recebido **não** depende do nível do jogador (pedido do Ever em 27/12/2026): só o Arquimago segura 20% e o Dragão do Vazio, 50%. Aventureiros e procurados (`Fighter`) ainda dividem conforme o nível, e
  o causado sobe até 26x (`damageScale`) conforme o nível de cada jogador; cada jogador a mais dá +50% de resistência.
  Um parry cancela o golpe no meio do tick dele: depois de ferir alguém, confira se `move` ainda é o mesmo.
  O boss segura o próprio item que solta. `Foes` decide quem um disparo ou perigo fere, tanto de boss quanto de jogador.
- **Serpente Astral:** cabeça mais 16 `PartEntity` que seguem o caminho da cabeça. Quem busca alvos usa `SkillCast.body`.
- **Altar e sala:** `AltarBlockEntity` controla a luta e fecha os vãos com `arena_barrier`. `Arenas` protege a sala de quebra,
  construção, explosão e habilidades. O altar apagado reacende com um Núcleo Arcano.
- **Dungeons:** geradas por código (`DungeonStructure` planeja, `DungeonPiece` e `Ruins` constroem), sem arquivos `.nbt`. Cada peça
  guarda a própria semente, porque é construída um chunk por vez. Biomas, distância e saques saem de `gerar_dados.py`.
- **Santuário do Vazio fechado (pedido do Ever em 26/12/2026):** usa as mesmas salas das outras, com o acabamento de `SanctumDecor`; nenhuma dungeon nova deve ser aberta. `RoomShape.ISLAND` só existe
  para os santuários abertos de mundos antigos.
- **Salas trancadas (pedido do Ever em 25/12/2026):** um `dungeon_seal` no piso de cada sala controla duas ondas e fecha os vãos com
  `dungeon_gate`; `RoomShape` diz quais são os vãos de cada formato. Ninguém pode ficar preso: sala vazia recomeça, mob sumido conta como
  vencido, mob fora do lugar volta, Pacífico abre e o portão deixa entrar quem está fora. As dungeons não têm mais geradores de mobs; só as ruínas.
- **Mobs das dungeons:** 4 por dungeon em `MobKind`, golpes em `MobAttacks`, com ticks de impacto iguais aos de `gerar_mobs.py`. O dano
  recebido é dividido por até 4 e o causado sobe até 3x conforme o nível do jogador. `Foes.Striker` é o que bosses e mobs têm em comum.
- **Dungeons das missões (pedido do Ever em 26/12/2026):** duas por rank do E ao S, em `tools/dungeons_missao.py` (textos, saques, pagamento) e `chefes_missao.py`
  (modelos). `QuestDungeons` guarda cada uma (dono, semente, estado) e constrói um pedaço por tick, com a entrada por último, a 160 blocos do dono. Nada dela está
  no gerador do mundo.
- **Andares (pedido do Ever em 26/12/2026):** `DungeonTheme.size()` diz andares, salas por andar e fração que tranca; `DungeonStructure.rooms` faz a planta. `STAIRS` é uma
  peça só com a sala de baixo e a de cima, e `doors` guarda portas, caminho marcado (`WAY`) e o andar de cima (`UPSTAIRS`). A sala do boss fica a leste de tudo, porque é
  mais alta que um andar. As de missão são construídas em até 5 ms por tick. Nas que nascem com o mundo, o jogo ignora peças a mais de 8 chunks do início
  (`WEST_SHIFT` centraliza a planta). As duas torres ficam em `Towers`. As do Nether e o Santuário são construídos no último passo da geração, e `NetherFeatureMixin` impede basalto e fungos de nascer nas salas.
- **Quebra-selos** (`SealBreakerItem`): marca a dungeon como `unsealed`, e cada selo abre sozinho. O tesouro que ninguém ganhou fica trancado, para não virar saque de graça.
- **XP das missões (pedido do Ever em 26/12/2026):** `GuildRank.questXp`, pago só em `Guild.claim`. Missões do trono e testes de rank não dão XP.
- **Saque das missões:** é sorteado e gravado em `Spoils` (data attachment, mantido na morte) no instante em que o boss cai, antes de qualquer cena. A tela só mostra o
  que está gravado, e cada clique grava de novo. `/saque` reabre. `Escape` anda no servidor; `EscapeScene` só filma, e as pedras que caem existem só no cliente.
- **"Vença um boss"** do rank B em diante usa a tag `minesla:strong_bosses`, porque os bosses de missão E a C são mais fracos que os do mundo.
- **Atlas:** o cliente desenha o que carrega (`AtlasRecorder`, 16 cores por chunk na thread do jogo) e uma thread própria junta e grava em
  `minesla_atlas/<id do mundo>` (`AtlasTiles`: 1 pixel vale 4, 16, 64 ou 256 blocos). O servidor só manda o id do mundo e as cidades, sem
  sementes, porque a conta de `Hash.mix` pode ser desfeita. Lugares visitados ficam em `Discoveries`, conferidos a cada 2 s por
  `AtlasService`. Missões e caçadas põem alvos com `AtlasMarkers.set(id, lista)`. `-Proteiro=atlas` tira as imagens da tela.
- **Reinos saem da semente:** `KingdomMap` fica preso ao gerador de biomas do mundo normal por um mixin; `CityPlan` nasce de um `Site` e `CityBuilder`
  constrói chunk por chunk no fim da decoração. Nada disso é salvo, então mudar a conta muda cidades em mundos que já existem.
- **Moradores são dados (pedido do Ever em 25/12/2026):** longe do jogador só existe `Resident.where(hora)`, uma conta. `CityLife` cria a criatura perto
  de alguém, no lugar e no afazer que a conta der, e a desfaz depois; ela nunca é salva. Aventureiros e caravanas seguem a mesma regra.
  Cada um só decide o próximo destino no começo da própria volta, senão a posição saltaria. Quem tem lugar fixo (loja, balcão, cocheiro) não se fere.
- **Um país, um arquivo:** `tools/pais_<nome>.py` tem lojas, preços locais, missões e falas. Os prédios são desenhados uma vez com os blocos de
  Nevária e `Palette` troca cada bloco; só telhado e árvore mudam de forma. O clima é uma conta do dia (`Weather`), sem nada salvo.
- **Preços vivos:** `Market` guarda só a pressão de cada item por país. O preço fica entre -30% e +30%, e um teste garante que comprar e revender o
  mesmo item nunca dá lucro, nem entre países. **Banco:** a conta fica em `Journey`; os juros são contados quando alguém abre o balcão.
- **Condições de luta** (`Challenge`): valem desde que o boss aparece, contado pela idade dele.
- **Coroas e guilda:** `Journey` é imutável, como `PlayerStats`, e só o servidor muda. O cliente manda `KingdomActionPayload` e `Talk.act` confere
  distância e profissão. As ofertas dependem do dia, do balcão e do rank, então reabrir a tela não sorteia de novo. Rank e título: ver "Honra".
- **Missões com cenário** (`QuestScenes`): a cena abre a 44 blocos, só existe com o dono por perto e as criaturas nunca voltam do disco.
- **Carruagem:** `Travel` conduz os passos no servidor e espera o destino carregar com a tela preta; `RideScene` só anda e filma.
- **Cidades protegidas** por `KingdomEvents.isCity`, dentro de `Arenas.isProtected`. `protegerCidades` desliga.
- **Construir nas cidades (pedido do Ever em 29/12/2026):** `PlayerBlocks` anota em cada chunk o que jogadores colocaram, e só isso quebra. `Arenas.onBreak` e `onPlace` são o ponto único da regra.
  Para saber se algo é da cidade, use `PlayerBlocks.isCitys`, não `isCity`. `-Proteiro=reino:construir` confere em uma cidade de verdade (linhas `[construir]`).
- **Chave Pessoal (pedido do Ever em 29/12/2026):** `OwnerKey` guarda o id do dono; `Locks.opens(jogador, dono)` diz se ele abre. Trancas de chave e cadeados ficam juntos em `CrimeData`; `keyed` diz
  quais só abrem com a chave. Quem segura uma chave de outro tranca em nome do dono dela.
- **Casas à venda (pedido do Ever em 29/12/2026):** `HomeListing` lista as casas em que ninguém mora, da planta; `KingdomData` salva só quem comprou. `LordHouses.ownerAt` é o ponto único de "de quem é
  esta casa". Mansões (`CityPlan.estates`, ids a partir de `ESTATE`) ficam em parques e são erguidas na primeira visita por `Mansion`, para valer em cidades que já existem; use `CityPlan.property` e
  `propertyAt` para incluí-las. `HouseTour` leva o jogador até a rua de cada casa, porque os chunks precisam estar carregados no cliente. Preços em `HomeKind`; textos em `tools/casas.py`, que roda depois de `mochilas.py` e antes de `bestiario.py`.
  O corretor é o último de `Residents`, fora da conta da população. `-Proteiro=reino:corretor` (e `:<país>`) visita, compra e confere (linhas `[construir]`).
- **Reputação** fica em `Fame`, dentro de `Journey`; só `Reputation` muda. Títulos dão bônus só quando estão em uso.
- **Honra (pedido do Ever em 26/12/2026):** o rank da guilda (10, 20, 35, 50, 75 e 100%) e até 2 títulos em uso (`Fame.worn`) se somam em `StatService.honor` e multiplicam o que os
  pontos deram, passando dos +500%. O limite de 4x de `SpeedService` continua. Títulos de reino valem para todos os status, menos Defesa (nenhum título dá Defesa), e somem com quem é procurado; Inimigo Público nunca.
- **Bolsa e juízo dos aventureiros (pedido do Ever em 26/12/2026):** `Pack` é só dado e enche em `Life`, sem criatura; `Outfit` é a escada de armaduras, `Goods` os achados e
  `HeroTrade` o negócio. Na luta, `Wits` decide avançar, estudar, recuar e desviar, e `Adventurer.judge`, fugir ou se render. `-Proteiro=reino:briga` mostra uma briga inteira; `reino:conversas`, as falas.
- **Cenas do trono** (`RoyalScenes`): o prêmio é entregue no fim da cena, e também se o jogador pular, sair ou cair a conexão.
- **Aventureiros e procurados são números (pedido do Ever em 25/12/2026):** `Life` é uma conta pura sobre `Realm`, feita a cada 200 ticks sem carregar chunks:
  onde está, em chão seco, e a tarefa (objetivo, obstáculo, fazendo, concluído, volta à guilda, passeio). `Adventures` cria a criatura a 60 blocos de alguém, no mesmo
  ponto e tarefa, e a desfaz a 96. Ela nunca é salva; só `AdventureData` é. Uma noite dormida conta. Caravanas (fase 11) devem usar o mesmo `Realm`.
- **Acessórios (pedido do Ever em 26/12/2026):** aventureiros têm sempre o modelo e o tamanho do jogador; capas, capuzes e afins são caixas por cima, em
  `Attire` (forma em `Piece`, quem veste em `WARDROBE`, pelo nome da skin), desenhadas por `AttireLayer`. `-Proteiro=reino:roupas:solaria` mostra todos.
- **Duelos** cancelam a morte dos dois lados em `Adventures.onDeath`. Quem sobrescreve `die` precisa conferir `dead`, porque o evento pode ter sido cancelado.
- **Contratos** são missões com `contract: true` e id `contract_<alvo>`. `Contracts.where` diz ao rival onde está o alvo; quem vence primeiro tira a missão do outro.
- **Textos e missões** dos reis ficam em `tools/corte.py`; dos aventureiros e contratos, em `tools/aventureiros.py`.
- **Bichos dos reinos:** cada um é uma linha em `WildKind`, golpes em `WildAttacks`, modelo em `gerar_bichos.py`, saque e textos em `WILD` de
  `gerar_dados.py` e biomas em `gerar_reinos.py`. `WildAnimal` se reproduz; `WildMonster` é hostil e escala com o nível. Os alvos são só quem ele
  persegue e jogadores. Os objetivos da IA são criados no construtor, porque `registerGoals` roda antes de `kind` existir.
- **Itens dos reinos:** `KingdomWeaponItem` e `KingdomSet` não têm receita, porque são vendidos. O Aconchego das comidas nunca passa de +15% de resistência.
- **Trovália:** modelos em `bichos_trovalia.py`, itens em `itens_trovalia.py`, lidos pelos geradores de sempre. `nascimentos_trovalia.py` diz o que
  nasce em cada bioma. O Cavalo dos Ventos (`WindHorse`) herda do cavalo do jogo, por isso não é um `WildAnimal`. O Fôlego para em +15% de energia.
- **Solária** fica em arquivos próprios: `tools/bichos_solaria.py`, `itens_solaria.py`, `dados_solaria.py` e `nascimentos_solaria.py`, lidos pelos
  geradores, e `SolariaAttacks`. O fogo dos monstros só acende quem apanha, nunca blocos. O Tempero nunca passa de +15% de dano, e cada
  peça da guarda segura 10% do dano de fogo (`KingdomArmorItem.fireLeft`). A aranha enterrada e o voo do tucano são poses escolhidas em `Wild`.
- **Umbrália:** modelos em `bichos_umbralia.py`, `armadura_umbralia.py` e `itens_umbralia.py`, chamados pelos geradores; golpes em `UmbraliaAttacks`;
  biomas de cada bicho em `nascimentos_umbralia.py`. `Wild.isHidden` vale para a árvore dormindo, o caracol na casca e a aranha sumida. A Lucidez
  (comidas) nunca passa de +15% de mana. `WitchFlask` usa o item de poção do jogo, só com outra cor.
- **Estelária:** modelos em `bichos_estelaria.py` e `itens_estelaria.py`, textos e receitas em `dados_estelaria.py`, nascimentos (`neoforge:add_spawns` nos biomas do
  jogo) em `nascimentos_estelaria.py`. `EstelariaSpawns` recusa a menos de 1.000 blocos do centro. O End não tem luz do céu, então `canSeeSky` é sempre falso lá: use a
  altura do terreno. `Sky` mantém quem voa acima das ilhas. `Temper.NEUTRAL` só luta com quem o fere; a baleia fica encalhada depois do mergulho para quem não voa.
- **Cindária:** `tools/bichos_cindaria.py`, `itens_cindaria.py`, `dados_cindaria.py` e `nascimentos_cindaria.py`; golpes em `CindariaAttacks`. Os bichos
  entram nos biomas do próprio Nether por `neoforge:add_spawns`. `LavaSwim` move a serpente: ela boia, salta para terra e fica 4 s ao alcance de quem luta da
  margem. A Pele de Cinza (comidas) nunca passa de 45% do dano de fogo e lava.
- **Reinos fora do mundo normal (fase 10):** `Country.LANDS` são os quatro do mundo normal; `Country.values()` inclui Cindária e Estelária, com uma cidade só
  em 0, 0 da própria dimensão. Use `KingdomMap.everywhere` para todas as cidades e `Site.isIn` antes de comparar posições. Missões com cenário dadas lá
  (`place: abroad`) acontecem no mundo normal; `Quest.dimension` diz onde. Textos dos dois reis em `tools/corte_alem.py`; lojas em `pais_cindaria.py` e `pais_estelaria.py`.
- **Entrada de Estelária:** `Watch.next` é a regra inteira (fora, perseguido, admitido, segundos de tolerância), salva em `STAR_WATCH`. Títulos só somem de quem é
  procurado. A cena está em `GateScenes`. `-Proteiro=reino:portao:estelaria` mostra as duas; `reino:mundo:<país>`, os lugares; `reino:servicos:<país>`, rei, ovo e balcões; `reino:fotos:<país>`, as capitais.
- **Fronteiras (fase 11):** `Outpost` e `Route` saem da semente, como as cidades; `OutpostBuilder` faz os fortes e as estradas até eles são niveladas (`Road.graded`), com
  ponte ou corte onde o terreno pede. O forte é construído antes da estrada, senão ela não chega ao portão. Textos, missões e carroça em `tools/fronteiras.py`.
- **Caravanas são números:** `CaravanLife` é uma conta pura sobre `World`, como `Life`; `Convoys` cria a carroça e os guardas a 72 blocos de alguém e os desfaz a 112. Só `BorderData` é salvo.
- **Guerras:** `Wars` decide tudo no servidor, com ou sem jogador; `Battle` só existe com alguém a 96 blocos do posto e não é salva. `Market.setMood` muda os preços de um país por
  alguns dias, sempre dentro dos ±30%. `BorderData.setTruce` impede guerras novas e deixa qualquer um negociar a paz (para a batalha final).
  `-Proteiro=reino:postos`, `reino:caravanas` e `reino:guerra` mostram; `/minesla posto`, `caravana` e `guerra` levam até lá.
- **Festivais (fase 12):** a data é uma conta do dia (`Festival.scheduled`), sem nada salvo. `Fair` monta a praça com criaturas e peças que nunca são salvas, e um jogo
  (`Game`) por vez. Prêmio e reputação, uma vez por festival. O desconto passa por `Market`, dentro dos ±30%. Textos, comidas e prêmios em `tools/festivais.py`.
- **Batalha final (fase 12):** `Alliance` guarda quem aceitou como feitos em `Fame`; com os seis, `setTruce` impede guerras novas. `LastBattle` manda em tudo e nunca é salva: a arena é a
  dimensão `minesla:void_arena`, `Arena` a constrói e quem estiver lá sem batalha volta para casa. O dano aos soldados é `AGAINST_ALLIES`; os números de nível alto passam por
  `VoidDragon.late`. O maior golpe (`COLLAPSE`) só sai quando Isolda pode erguer os escudos. Textos em `tools/batalha_final.py`, modelo em `dragao_vazio.py`.
- **Câmera das cenas:** `CameraMixin` entra no fim de `Camera.setup`, porque o evento do NeoForge roda antes de a posição ser definida. Toda cena usa `Cinema`.
- **Dimensão extra:** `WorldDimensionsMixin` evita que ela sozinha mostre o aviso de mundo experimental.
- **Portais de Cindária (pedido do Ever em 29/12/2026):** um portal do Nether dentro da cidade abre `GatewayScreen` em vez de levar a um lugar qualquer. `Gateways.touch` (chamado por
  `NetherPortalBlockMixin`) pergunta e `Gateways.act` confere e leva. `-Proteiro=reino:portal:cindaria` testa tudo; `reino:portal:ocupada:cindaria`, só a praça ocupada.
- **Ir longe sem travar:** use `Arrival.go`, que carrega os chunks antes de levar o jogador; teleportar direto para terreno novo prende o servidor por segundos. A lista de moradores
  de uma capital custa cerca de 1 s, então `Residents.prepare` a calcula em outra thread quando alguém chega a 900 blocos.
- **Nether e End já visitados** ficam como estavam (`OldDimensions`), porque a cidade nasceria cortada.
- **Mochilas:** o conteúdo fica em `Backpacks` (`SavedData`) e o item leva só um id e um resumo, porque com chips passam de dois mil espaços. O que era salvo no item até a
  0.16 (`DataComponents.CONTAINER`) é passado para lá em `Backpacks.get`. O espaço da mochila aberta fica travado e a tela só vale enquanto for a mesma pilha; é o que impede
  duplicar ou perder itens. Pilhas passam de 99: a quantidade é salva à parte e nada sai do espaço acima de uma pilha normal. Setas, abas e mudança de tamanho abrem outro
  `BackpackMenu` sem mandar fechar a tela e levam o item do cursor. Entregas de missão usam `Backpacks.held` e `take`, que olham o inventário e as mochilas; lojas e a venda na guilda só olham o inventário.
- **Chips (pedido do Ever em 29/12/2026):** números em `ChipType`; ícones, receitas e textos em `tools/mochilas.py`, que roda depois de `utilidades.py`. Repetidos somam. `canReplace` recusa tirar um chip
  que deixaria itens sem lugar. `-Proteiro=mochilas:setas` e `mochilas:chips` conferem pela tela.
- **JEI (pedido do Ever em 29/12/2026):** usamos o JEI original, instalado à parte, e não um menu nosso. As receitas aparecem sozinhas; `JeiSupport` só ensina a tela da mochila. O JEI é opcional:
  nenhuma outra classe pode citar `JeiSupport`. Tela nova com peças fora da janela precisa entrar em `getGuiExtraAreas`. `-Pjei -Proteiro=jei` confere receitas, itens e o botão de mover (linhas `[jei]`).
- **Montarias (pedido do Ever em 29/12/2026):** números em `MountKind`. A domada é um dado (`Steed`, em `Stable`), que só `Stables` muda; a criatura nunca é salva, some longe do dono e, em vez de morrer,
  descansa 2 minutos. Quem conduz é o cliente do dono, como nos cavalos. A velocidade passa por `Mount.speedFor`: pelo menos 1,25x a do dono a pé, no máximo 30 blocos por segundo, 13 perto de boss e menos sem
  terreno pronto. As selvagens vêm de `MountSpawner`, e não dos biomas, para existirem também em mundos antigos. Montado não se rola nem se usa habilidade de arma. Os ticks de impacto acompanham `montarias.py`.
- **Grupo (pedido do Ever em 29/12/2026):** `Parties` (`SavedData`) guarda quem está em cada um; convites não são salvos. `Parties.near` (96 blocos) decide quem divide XP e missões, e
  `Parties.spares` protege amigos e animais deles em `SkillCast.isEnemy` e no evento de dano. Nada liga a missão de um à do outro: `SharedQuests.isSame` (mesmo id e lugar) basta. Uma missão nova
  que ande com o que o jogador faz deve usar `Guild.deliverTogether`. Uma cena ou dungeon de missão é uma só para o grupo e passa para um amigo se o dono sair. `QuestDungeons.watch` muda de lugar a
  missão de quem chega onde a dungeon é, ou foi, de outra pessoa.
- **Crítico (pedido do Ever em 26/12/2026):** sorteado por acerto em `Criticals`, no evento de dano, para arma, habilidade, magia e flecha; o de pulo está desligado.
  Só artefatos mudam `crit_chance` e `crit_damage`. `Criticals.forceNext` garante o próximo e `wasCritical` avisa quem desenha. Nos testes, `StatTests.player` zera a chance.
- **Artefatos (pedido do Ever em 26/12/2026):** `Artifact` (sorteio, nível) é um componente do item, imutável; os cinco equipados ficam no attachment `artifacts`. Nenhuma
  porcentagem passa de 65% (`ArtifactStat.cap`) e as deles usam `ADD_MULTIPLIED_BASE`. Bônus que são só números ficam em `ArtifactSet`; os que dependem da luta, em `SetPowers`.
  Só vêm de `Artifacts.forDungeon(random, rank)`, no fim das dungeons de missão. Não dão corte de dano. `python3 tools/artefatos.py` faz ícones, modelos e textos;
  os números dos bônus estão escritos lá também. `-Proteiro=artefatos` mostra a tela.
- **Pesca (pedido do Ever em 29/12/2026):** `FishingGame` é uma conta pura (semente, regras e ticks em que o botão mudou). O cliente joga sem atraso (`FishingHud`) e manda só os toques; `Angling`
  refaz a partida e confere o tempo antes de entregar. Mudou a conta, mudam os dois lados juntos. `fishingDifficulty` simula reflexos de 0,2 a 0,6 s e escreve as linhas `[pesca]`: use para calibrar.
  O sorteio é na fisgada; recordes e a sorte do boss ficam como feitos em `Fame`. No Nether a boia flutua na lava (`FishingHookMixin`).
- **Almirante Afogado:** `BossKind.isMarine`. Não tem dungeon nem conta para Senhor das Dungeons (`isWorld`); anda sobre líquidos e some após 2 minutos sem luta. Modelo em `tools/almirante.py`.
- **Encantamentos (pedido do Ever em 26/12/2026):** 30, só em livros. Números em `Enchant`; dados, tags e textos em `tools/encantamentos.py`. `EnchantBooks` é um
  modificador de saque que reconhece a dungeon pelo nome da tabela (`chests/<tema>`, `_treasure`, `entities/<boss>`), então não renomeie essas tabelas. Os 5 únicos são os de
  um nível só, vêm de bosses de missão A e S e cada item aceita um. Nenhum mexe no crítico, e a Resistência Arcana entra no limite de 50%. `-Proteiro=encantamentos` mostra.
- **Blocos decorativos (pedido do Ever em 26/12/2026):** `decor.json`, escrito por `tools/decoracao.py`, é a lista; `DecorBlocks` registra cada linha e o `kind` escolhe a classe.
  São modelos comuns, sem criatura nem desenhista, por causa do peso nas capitais; só quem mostra um item ou guarda coisas tem `BlockEntity`. Peças grandes têm a propriedade
  da parte e saem inteiras. `Canvas.decor` põe nas cidades a versão do país e `Canvas.taste` sorteia à parte, para não mudar o resto da cidade.
- **Casas (pedido do Ever em 26/12/2026):** `Homes` mobília e enfeita todas, conforme o bairro e a família; `Room` só aceita uma peça se o chão livre continuar ligado. Usa `Canvas.taste`.
- **Peso das capitais:** `FarRooms` não desenha os blocos decorativos de dentro das casas a mais de 4 seções da câmera (decide pela luz do céu; no Nether e no End, desenha tudo).
  `moldes.py` tira as faces cobertas, a fogueira de dentro das casas (`Canvas.hearth`) não solta fumaça e barris só ganham entidade quando abertos. Meça com `reino:peso` antes e
  depois de encher uma cidade, na mesma hora, porque a máquina varia.
- **Placas (pedido do Ever em 26/12/2026):** `Signposts` acha o caminho pelas ruas, com preferência pelas avenidas, e a seta é de quem lê. Os textos (`signpost.minesla.*`) saem de
  `decoracao.py` em duas linhas, porque uma placa corta o que não cabe. O Atlas marca a guilda e o castelo por `CityPlan.guildDoor` e `castleGate`, contas fixas, porque o cliente
  não recebe a semente; um teste confere com a planta.
- **Rotinas (pedido do Ever em 26/12/2026):** três listas de `Errand` por morador em `Routines`, uma sorteada por dia; cada compromisso tem um lugar só da pessoa, para ninguém se amontoar.
- **Plantas com versão:** mudou loja, porta ou lote, crie outra em `Site.layout`; `Layouts` lembra a de cada cidade que já existe no mundo.
- **Roubos e trancas (pedido do Ever em 26/12/2026):** `kingdom/crime`. Furto sem ninguém ver não custa nada, ameaça custa 15 e ser visto, 25. `Locks.attempt` testa chave, gazua, chave arcana, cajado e Força
  (100 na porta, 150 no baú; magia só com chave ou magia). O que cada um tem sai da semente; `CrimeData` salva só o que mudou.
- **Venda na guilda (pedido do Ever em 26/12/2026):** `GuildTrade`. Cidade menor compra solto com limite por semana e nunca arma de boss; capital, só lotes, 3 de cada por guilda. Um teste garante que comprar e
  revender nunca dá lucro.
- **Bebidas:** `Drink` diz copo, ingrediente e efeito. Shift põe na mesa, sem Shift bebe. `TIPSY` só balança a câmera.
- **Fregueses** (`Job.PATRON`) entram por último em `Residents`, só sentam em cadeira livre (`Seat.isFree`) e não contam na população. As cadeiras vêm de `Landmarks.chairs`, que precisa bater
  com o que `Landmarks.tables` constrói.
- **Baús das dungeons:** `DungeonChestBlock`, um por tema, com GeckoLib. O do boss é o mesmo bloco com `BOSS`, e abre em `openForVictory`. Dungeons já construídas ficam com o baú antigo.
- **Bestiário (pedido do Ever em 29/12/2026):** `Bestiary` (attachment) só guarda abates por tipo; o resto sai do data map `minesla:bestiary` (`Creature`). Ao entrar, vale o maior entre ele e as estatísticas
  do jogo, para mundos antigos e criaturas novas. `Hunting.damage` entra em `Criticals`: fraqueza +20% (+10% em bosses), página completa +10%. Cada capítulo soma 1% em `StatService.honor`, menos Defesa.
  `Drop` lê os drops da tabela de saque. Magia passa a escola em `MagicService.hurt`; sem escola não acerta fraqueza. Criatura nova: uma linha em `tools/bestiario.py`, e um teste cobra.
  `/minesla bestiario <jogadores>` completa tudo.
- **Abas do criativo:** nove, no enum `Tab` de `ModItems`. Todo item precisa estar em exatamente uma (há um teste).
- **Armas de boss** (`BossWeaponItem`) não têm receita e não são `WeaponItem`. O Olho do Arquimago é um cajado do Vazio.
- **Testes** ficam em `src/gametest`, um mod separado que não entra no jar.
- **Bibliotecas:** Player Animation Library 1.1.7 (MIT), embutida no nosso `.jar`, então o jogador instala um arquivo
  só. GeckoLib 4.9.6 (MIT), também
  embutida, para armaduras e bosses.
- O mundo de `runs/gametest` fica entre uma rodada e outra; se `robbingPeople` achar um bolso vazio, apague a pasta e rode de novo.
- O jogo cerca cada teste com barreiras: quem precisa enxergar ou atirar chama `BossTests.floor` antes.
- Nos testes, use `BossTests.whenTicking` e `later` quando algo sai da plataforma: chunks vizinhos podem não estar rodando, e agendar
  com `runAfterDelay` de dentro de outro agendamento quebra o servidor de testes.
- Licença ainda não escolhida pelo Ever; por enquanto "All Rights Reserved" no `neoforge.mods.toml`.
