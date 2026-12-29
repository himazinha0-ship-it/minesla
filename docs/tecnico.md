# Documentação técnica de Minesla: Swords, Legends & Arcana

Esta parte é para quem vai mexer no código. O funcionamento do jogo está no [guia do jogador](guia.md), e o motivo de cada decisão está no [CLAUDE.md](../CLAUDE.md).

## Base

| Item | Valor |
| --- | --- |
| Minecraft | 1.21.1 |
| NeoForge | Compilado com 21.1.268; aceita 21.1.200 ou mais novo |
| Java | 21, de 64 bits |
| Identificador | `minesla` |
| Pacote | `dev.minesla.rpg` |
| Bibliotecas dentro do `.jar` | GeckoLib 4.9.6 e Player Animation Library 1.1.7, ambas MIT |
| Versão do mod | `mod_version`, em `gradle.properties` |

## Comandos

| Comando | O que faz |
| --- | --- |
| `./gradlew build` | Compila. O `.jar` sai em `build/libs/` |
| `./gradlew runClient` | Abre o jogo com o mod |
| `./gradlew runServer` | Abre um servidor com o mod |
| `./gradlew runGameTestServer` | Roda os testes automáticos dentro do jogo e fecha. Com `"-Ptestes=<regex>"`, só os testes com aqueles nomes |
| `./gradlew runSmokeClient -Proteiro=status` | Abre o jogo, segue um roteiro, salva imagens e fecha |

No Windows, use `gradlew.bat` no lugar de `./gradlew`.

Os roteiros são `batalha:golpes`, `batalha:cenas`, `batalha:luta` e `batalha:arma` (a batalha final), `reino:festival` (ou `reino:festival:jogos`, `reino:festival:<país>`), `status`, `combate`, `itens`, `magias`, `bosses` (ou um só, como `bosses:tomb_king`) `dungeons`, `missao` (as dungeons das missões; `missao:goblin_den` mostra uma e `missao:fuga:goblin_den`, o desmoronamento e o saque), `mobs` (ou um tema, como `mobs:arcane_tower`), `salas`, `mochilas`, `pesca` (o minigame, o Almirante e a habilidade da âncora), `barras` (corações e vida dos mobs), `dano` (números de dano e texto dos conjuntos), `nevaria` (ou `nevaria:mobs` e `nevaria:itens`), `trovalia` (com as mesmas partes), `decoracao` (ou `decoracao:reinos`, `:comuns`, `:uso` e `:baus`, os baús das dungeons), `solaria` (ou `solaria:fila`, `:golpes`, `:itens`), `atlas`, `reino` (ou `reino:vida`, `:corte`, `:gente`, `:estrada`, `:cacadores`, `:ruas`, `:missoes`, `:cidades`, `:predios`, `:postos`, `:caravanas`, `:guerra`, `:festival`, `:moveis` (móveis e fregueses nas cidades), `:casas` (uma casa de cada bairro), `:placas` (placas das ruas e Atlas de perto), `:guilda`, `:castelo` e `:peso`, que mede quadros) e `velocidade` (blocos por segundo, nas linhas `[velocidade]`; `velocidade:mundo` corre em terreno novo). O roteiro `parry` mede a duração de quadros e ticks, nas linhas `[tempo]` e `[lento]` da saída. As imagens ficam em `runs/smoke/screenshots`. `-Ppasta=runs/outra` troca a pasta. Para textos em português, crie `options.txt` nela com a linha `lang:pt_br`. Sem monitor, coloque `xvfb-run -a -s '-screen 0 1280x720x24'` na frente.

## Onde fica cada coisa

Os pacotes abaixo ficam em `src/main/java/dev/minesla/rpg`.

| Pacote | Conteúdo | Comece por |
| --- | --- | --- |
| `stats` | Níveis, XP e atributos | `StatService`, `PlayerStats`, `Stat` |
| `combat` | Energia, roll, parry e duas armas | `CombatService`, `CombatEvents` |
| `combat.skill` | Uma classe por habilidade e a quebra de blocos | `SkillCast`, `TerrainBreaker` |
| `bestiary` | Abates, fraquezas e bônus do Bestiário | `Hunting`, `Creature` |
| `gear` | Minérios, armas, armaduras e bônus de conjunto | `OreMaterial`, `WeaponType`, `ArmorSet` |
| `magic` | Mana, escolas, magias e cajados | `Spell`, `SpellEffects`, `MagicService` |
| `entity` | Projéteis, áreas de magia e perigos no chão | `SpellZone`, `Hazard`, `BossShot` |
| `boss` | Os seis bosses do mundo, os doze das missões, o da pesca e os golpes deles | `BossKind`, `BossMoves`, `QuestBossMoves`, `BossEntity` |
| `dungeon` | Geração das estruturas, salas trancadas, altar, baús e proteção da sala | `DungeonChestBlock`, `DungeonStructure`, `DungeonPiece`, `SealBlockEntity`, `AltarBlockEntity` |
| `dungeon.quest` | Dungeons das missões: surgir, desmoronar, fuga e saque guardado | `QuestDungeons`, `QuestDungeon`, `Escape`, `Spoils`, `QuestCrew` |
| `fishing`, `client.fishing` | Pesca: o minigame (uma conta pura sobre a semente e os toques), o sorteio, os peixes e a barra | `Angling`, `FishingGame`, `FishKind`, `FishingHud` |
| `mob` | Mobs das dungeons e os golpes deles | `MobKind`, `MobAttacks`, `DungeonMob` |
| `kingdom` | Progresso do jogador nos reinos, borda, proteção das cidades e o que jogadores constroem nelas | `Journey`, `KingdomEvents`, `PlayerBlocks` |
| `kingdom.world` | Países, biomas, terreno, estradas, a caverna de Cindária, as ilhas de Estelária e onde fica cada cidade | `KingdomMap`, `Country`, `Site`, `Cavern`, `Isles`, `OldDimensions` |
| `kingdom.city` | A planta de cada cidade e a construção, chunk por chunk | `CityPlan`, `CityBuilder`, `Landmarks` |
| `kingdom.people` | Moradores como dados, a rotina e as criaturas perto do jogador | `Resident`, `CityLife`, `Talk` |
| `kingdom.guild`, `kingdom.travel` | Missões, ranks, condições de luta e a viagem de carruagem | `Guild`, `QuestScenes`, `Challenge`, `Travel` |
| `kingdom.fame`, `kingdom.court` | Reputação, títulos, audiências, histórias, cenas, emissário e casa de Lorde | `Reputation`, `Title`, `Court`, `RoyalScenes` |
| `kingdom.home` | Casas à venda: preços, compra e a visita com a câmera | `HomeKind`, `Homes`, `HouseTour`; a lista e a mansão ficam em `kingdom.city` (`HomeListing`, `Mansion`) |
| `kingdom.adventure` | Aventureiros, procurados, contratos, caçadores e notícias | `Life`, `Adventures`, `Fighter`, `Wits`, `Pack`, `Outfit`, `HeroTrade`, `HeroTalk`, `Contracts` |
| `kingdom.border` | Caravanas, postos de fronteira e guerras | `Borders`, `CaravanLife`, `Convoy`, `Wars`, `Battle`, `Soldier` |
| `kingdom.trade` | Lojas, serviços, preços vivos, banco e moedas | `Shop`, `Services`, `Market`, `Bank`, `CrownItem` |
| `kingdom.gateway` | A guarda e a cena do portão de Estelária, os portais e as saídas | `Watch`, `GateScenes`, `Gateways`, `StarGateBlock` |
| `client.kingdom` | Telas dos reinos, balões, neve e a cena da carruagem | `KingdomClient`, `RideScene` |
| `kingdom/festival` | Festivais: calendário, montagem da praça, jogos e conversas | `Festival`, `Fair`, `Games`, `FestivalTalk` |
| `finale` | Batalha final: aliança dos reis, arena, dragão, golpes, ajuda dos reis e cenas | `Alliance`, `LastBattle`, `VoidDragon`, `DragonAttacks`, `Council`, `Arena` |
| `kingdom/atlas`, `client/atlas` | Atlas do Viajante: descobertas no servidor; gravação do mapa e tela no cliente | `AtlasService`, `Discoveries`, `AtlasRecorder`, `AtlasTiles`, `AtlasScreen` |
| `kingdom.wild` | Animais e monstros dos biomas dos reinos | `WildKind`, `WildAttacks`, `SolariaAttacks`, `UmbraliaAttacks`, `EstelariaAttacks`, `WildSpawns`, `EstelariaSpawns`, `Sky` |
| `kingdom.food` | Comidas dos reinos e os efeitos Aconchego, Fôlego, Tempero e Lucidez | `KingdomFoodItem` |
| `artifact` | Artefatos: sorteio, níveis, conjuntos e a tela. O crítico fica em `combat.Criticals` | `Artifact`, `Artifacts`, `ArtifactSet`, `SetPowers`, `ArtifactMenu` |
| `enchant` | Os 30 encantamentos: números, efeitos na luta e na sobrevivência e de onde vêm os livros | `Enchant`, `EnchantCombat`, `EnchantSurvival`, `EnchantBooks` |
| `decor` | Móveis, enfeites, assentos, bebidas, barril, quadro de missões e boneco de treino | `DecorBlocks`, `DecorSpec`, `DecorBlock`, `Drink`, `Seat` |
| `backpack` | Mochilas e chips: `Backpacks` guarda o conteúdo no mundo, `ChipType` tem os números, `BackpackTicker` faz os chips agirem | `Backpack`, `BackpackMenu`, `Crafting` |
| `mount`, `client.mount` | Montarias: `Steed` e `Stable` são os dados, `Stables` é o único que os muda, `Mount` é a criatura. Tecla, painel e estábulo no cliente | `MountKind`, `Stables`, `Mount`, `MountAttacks`, `MountSpawner` |
| `party`, `client/party` | Grupo de amigos: quem está nele, convites, dano entre amigos e missões juntas | `Parties`, `SharedQuests`, `PartyScreen`, `PartyHud` |
| `network` | Mensagens entre cliente e servidor | `ModNetwork` |
| `registry` | Registro de itens, blocos, atributos e efeitos | `ModItems`, `ModBlocks` |
| `client` | Telas, HUD, teclas, animações e desenho | `MineslaClient` |
| `command` | O comando `/minesla` | `MineslaCommands` |
| `mixin` | A única alteração direta no jogo: mobs atordoados param | `LivingEntityMixin` |

Os testes ficam em `src/gametest`, um mod separado que não entra no `.jar`.

## Regras do projeto

- O servidor decide tudo. O cliente envia o pedido, mostra animações e desenha a tela.
- `StatService` é o único lugar que altera o progresso de um jogador.
- Toda quebra de bloco passa por `TerrainBreaker`, que confere a regra do mundo e as proteções.
- Energia e mana guardam só o último gasto. O valor atual é calculado, sem mensagens a cada tick.
- Texto novo entra nos dois idiomas, `pt_br.json` e `en_us.json`.

## Arquivos gerados

Modelos, texturas, animações, receitas e saques saem dos scripts Python em `tools`. Edite o script e rode de novo; uma mudança feita direto no arquivo gerado se perde.

| Script | O que gera |
| --- | --- |
| `conteudo.py` | Nada sozinho: tem as tabelas de materiais e nomes usadas pelos outros |
| `modelagem.py` | Nada sozinho: é o motor dos modelos 3D |
| `gerar_dados.py` | Receitas, saques, tags, minérios no mundo, estruturas e textos dos itens |
| `gerar_itens.py` | Modelos e texturas dos itens |
| `gerar_armaduras.py` | Modelos e texturas das armaduras |
| `gerar_icones.py` | Ícones de habilidades e magias |
| `artefatos.py` | Ícones, modelos e textos dos artefatos |
| `encantamentos.py` | Dados, tags e textos dos encantamentos |
| `decoracao.py` | Blocos decorativos: modelos, receitas, saques, textos e `decor.json`, que o jogo lê. Rode depois de `gerar_dados.py` e `gerar_reinos.py` |
| `moveis.py`, `enfeites.py`, `texturas_decoracao.py`, `moldes.py` | Nada sozinhos: as peças de cada reino, as comuns, as texturas e o motor de `decoracao.py` |
| `baus.py` | Modelos, animações e saques dos baús das dungeons. Rode depois de `decoracao.py` |
| `gerar_texturas.py` | Outras texturas |
| `gerar_moradores.py` (`accessories`) | O tecido, metal, couro e pelo dos acessórios 3D; as peças e quem as usa estão em `Attire.java` |
| `gerar_animacoes.py` | Animações do jogador |
| `gerar_mobs.py` | Modelos, animações e ovos dos mobs das dungeons |
| `gerar_bichos.py` | Modelos, animações e ovos dos animais e monstros dos reinos |
| `bichos_<país>.py`, `itens_<país>.py`, `nascimentos_<país>.py`, `pais_<país>.py` | Nada sozinhos: são as tabelas de cada país, lidas pelos outros |
| `gerar_reinos.py` | Biomas, lojas, missões e tags dos reinos |
| `utilidades.py` | Itens utilitários, chave, trancas, roubos e venda na guilda: ícones, receitas e textos. Rode por último |
| `pesca.py` | Peixes, pratos, isca e ícones da barra: desenhos, receitas, tags, preços e textos. Rode depois de `mochilas.py` |
| `almirante.py` | Nada sozinho: o modelo do Almirante Afogado e a âncora, feitos por `gerar_chefes.py` |
| `bestiario.py` | Páginas, fraquezas, textos, ícones e receita do Bestiário. Rode depois de todos os que mexem em textos |
| `textos_reinos.py` | Nada sozinho: tem todos os textos dos reinos, nos dois idiomas |
| `montarias.py` | Montarias: modelos, animações, ovos, comidas e textos. Rode depois de todos os que recriam textos |
| `corte.py`, `aventureiros.py` | Nada sozinhos: falas, histórias dos reis, ranks A e S, aventureiros, procurados, contratos e notícias |
| `festivais.py` | Textos, comidas e prêmios dos festivais, lidos pelos outros geradores |
| `batalha_final.py`, `dragao_vazio.py` | Textos da batalha final; modelo e animações do Dragão do Vazio e a arma dele, feitos por `gerar_chefes.py` |
| `fronteiras.py` | Textos dos postos, caravanas e guerras e as 8 missões de guerra, lidos por `gerar_reinos.py`; rodado sozinho, faz a carroça |
| `gerar_moradores.py` | Aparências dos moradores, aventureiros e procurados, e a carruagem |
| `gerar_chefes.py` | Modelos e animações dos bosses e modelos das armas deles |

## Mudanças comuns

### Ajustar números

| O que mudar | Onde |
| --- | --- |
| Efeito máximo de um atributo | `Stat` |
| Nível máximo, pontos por nível e XP por nível | `PlayerStats` |
| Custo e recarga de habilidades | `WeaponSkill` |
| Dano de uma habilidade | A classe dela em `combat.skill` |
| Custo e recarga de magias | `Spell` |
| Dano de magias | `SpellEffects`, `SpellProjectile` e `SpellZone` |
| Dano, ritmo e alcance das armas | `WeaponType` e `OreMaterial` |
| Armas dos bosses | `ModItems` |
| Vida, dano e velocidade dos bosses | `BossKind` |
| XP dos minérios | `data/minesla/data_maps/block/mining_xp.json` |
| Receitas, saques e frequência de minérios e dungeons | `tools/gerar_dados.py` |

Depois de mudar um número, atualize também a tabela dele no guia.

### Mudar preços e missões

**Rotinas:** `Routines` escreve três listas de `Errand` por morador e `Resident.where` escolhe a do dia. Continua sendo só uma conta. **Plantas:** `Site.layout` diz com qual versão da planta aquela cidade nasceu (`Layouts` guarda as que já existem no mundo), então mudar lojas ou portas não estraga cidades antigas. **Roubos** ficam em `kingdom/crime`: o que cada um tem e o que é trancado sai da semente, e `CrimeData` salva só o que os jogadores mudaram.

O que é igual em todos os países e o que é de Nevária fica em `SHOPS` e `QUESTS`, em `tools/gerar_reinos.py`, com os textos em `textos_reinos.py`. Trovália, Solária e Umbrália têm um arquivo cada, `tools/pais_<nome>.py`, com lojas, preços locais, missões e falas. O resultado são arquivos simples em `data/minesla/shops`, `data/minesla/market` e `data/minesla/guild_quests`, que um datapack pode trocar ou completar. `/reload` aplica na hora. Um teste impede que algo seja comprado e revendido com lucro, mesmo com os preços vivos nos extremos: por unidade, a loja precisa pagar menos de uns 53% do que cobra.

### Criar um aventureiro ou um procurado

1. Crie uma linha em `Hero` ou `Outlaw`, com nome, nível, estilo, país e arma.
2. Escreva as falas em `tools/aventureiros.py` e a roupa em `HEROES` ou `OUTLAWS`, em `gerar_moradores.py`.
3. Rode `gerar_moradores.py`, `gerar_dados.py` e `gerar_reinos.py`. Os testes dizem se faltar um texto ou um contrato.

O que ele pode achar está em `Goods`, com o preço; a escada de armaduras, em `Outfit`. A loja sempre cobra mais do que um aventureiro paga, e um teste confere isso.

### Pôr uma criatura no Bestiário

Escreva uma linha em `PAGES`, em `tools/bestiario.py`, no capítulo certo: abates para completar, duas fraquezas e a história nos dois idiomas. Rode o script. Os drops vêm da tabela de saque da criatura, então não precisam ser escritos. O teste `everyCreatureHasAPage` falha se uma criatura do mod ficar sem página; gente e bonecos ficam na lista `NOT_CREATURES`. Uma arma nova que não seja `WeaponItem` entra em `STRIKES`.

### Criar uma habilidade de arma

1. Crie a classe em `combat.skill`, estendendo `SkillCast`. O método `tick` roda uma vez por tick, no servidor.
2. Adicione a habilidade em `WeaponSkill` e uma ação de mesmo nome em `CombatAction`.
3. Crie a tag `data/minesla/tags/item/skill/<nome>.json` com as armas que a usam.
4. Faça a animação em `gerar_animacoes.py`, o ícone em `gerar_icones.py` e os textos `skill.minesla.<nome>`.

### Criar um encantamento

1. Acrescente o nome, os níveis e o valor por nível em `Enchant`.
2. Acrescente a linha em `tools/encantamentos.py`, com o grupo de itens e o texto, e rode o script.
3. Escreva o efeito em `EnchantCombat` ou `EnchantSurvival` e um teste em `EnchantTests`.

Os livros entram no saque sozinhos: `EnchantBooks` sorteia entre todos.

### Criar um bloco decorativo

1. Desenhe a peça em `tools/moveis.py` (uma por reino) ou `tools/enfeites.py` (comum) e chame `add` em `tools/decoracao.py` com nome, tipo, tamanho e receita.
2. Rode `python3 tools/decoracao.py`. O bloco e o item são registrados a partir de `decor.json`; só um comportamento novo pede código, em `DecorBlocks`.
3. Para pôr nas cidades, use `Canvas.decor("chair", ...)`, que escolhe a versão do país. Dentro das casas, use `Room` (em `Homes`), que só põe a peça se ainda der para andar pela sala.

### Criar um golpe de boss

1. Adicione o golpe à lista do boss em `BossMoves`: animação, duração, tick em que ele para de mirar, recarga, distância mínima e máxima e etapa da luta.
2. Faça a animação em `gerar_chefes.py`, com o impacto no mesmo tick do código.
3. Use `Hazard` para golpes no chão, porque ele já mostra o círculo de aviso.
4. Veja o resultado com `-Proteiro=bosses:<id>`.

### Criar uma dungeon de missão

1. Em `tools/dungeons_missao.py`, adicione a linha com rank, boss, arma e habilidade, e a história. Saques e pagamento saem do rank.
2. Faça o modelo do boss e da arma em `tools/chefes_missao.py` e os golpes em `QuestBossMoves`.
3. Adicione o tema em `DungeonTheme`, os mobs em `QuestCrew` e a decoração em `QuestDecor`.
4. Rode `gerar_chefes.py`, `gerar_dados.py` e `gerar_reinos.py`. Veja com `-Proteiro=missao:<tema>` e `-Proteiro=bosses:<boss>`.

### Criar um minério

1. Adicione o material em `tools/conteudo.py` e em `OreMaterial`, com o mesmo id.
2. Dê a ele um bônus em `ArmorSet` e um tipo de rocha em `ModBlocks`.
3. Rode os geradores de dados, itens e armaduras.

## Para datapacks e outros mods

- **Dar uma habilidade a outra arma:** coloque o item na tag `minesla:skill/<nome>`. Isso também libera o parry com ela.
- **Usar outra arma em dupla:** coloque o item na tag `minesla:one_handed`.
- **Proteger blocos das habilidades e magias:** use a tag de blocos `minesla:skill_immune`.
- **Dar XP de RPG a um bloco:** use o data map `minesla:mining_xp`.
- **Aceitar os encantamentos do mod em outro item:** use as tags `minesla:enchantable/<grupo>`, como `weapon`, `staff` e `armor`.
- **Pôr uma criatura no Bestiário:** use o data map de criaturas `minesla:bestiary`, com `chapter`, `kills`, `weaknesses` e, se ela solta algo fora da tabela de saque, `extra`. A história é o texto `entity.<mod>.<criatura>.bestiary`.
- **Dizer como uma arma fere:** use as tags `minesla:strike/slash`, `pierce` ou `crush`.
- **Atributos do mod:** `minesla:resistance`, `minesla:max_mana`, `minesla:spell_power`, `minesla:mana_regen` e `minesla:max_energy`.
- **Proteção de terreno:** as habilidades disparam o evento normal de quebra de bloco, então respeitam mods de proteção.

Nomes das habilidades nas tags: `whirlwind`, `ground_slam`, `storm_dash`, `backstab`, `blade_rush`, `fissure`, `quake`, `sword_wave`, `impale`, `reap`, `kings_ruin`, `arcane_gaze`, `arcane_blade`, `forge_heart`, `ash_harvest`, `ritual`, `horizon`, `void_rift` e `astral_fangs`.

## Publicar uma versão

1. Aumente `mod_version` em `gradle.properties`.
2. Rode `./gradlew build` e `./gradlew runGameTestServer`.
3. Abra o jogo com os roteiros das partes que mudaram e confira as imagens.
4. Atualize o guia, se algum número, receita ou nome mudou.
5. Envie o `.jar` de `build/libs/`.

A licença do mod ainda não foi escolhida. Por enquanto, o arquivo do mod diz "All Rights Reserved".
