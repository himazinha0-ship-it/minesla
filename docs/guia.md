# Guia de Minesla: Swords, Legends & Arcana

Minesla: Swords, Legends & Arcana transforma o Minecraft Java 1.21.1 em um RPG. Você começa com 5 corações, sobe de nível, monta sua build, luta com duas armas, conjura magias e enfrenta seis bosses em dungeons e trabalha para quatro reinos. Este guia vale para a versão 0.9.4 do mod.

## Instalação

1. Instale o Minecraft Java 1.21.1 e abra o jogo uma vez.
2. Instale o [NeoForge](https://neoforged.net/) da linha 21.1, versão 21.1.200 ou mais nova.
3. Coloque o arquivo `minesla-neoforge-1.21.1-....jar` na pasta `mods`. No Windows, ela fica em `%appdata%\.minecraft\mods`.
4. Ao trocar de versão, apague o `.jar` antigo do Minesla e deixe só o novo na pasta.
5. No launcher, escolha o perfil do NeoForge e clique em Jogar.

O mod não precisa de nenhum outro arquivo: as bibliotecas de animação já vêm dentro dele. Em multiplayer, o servidor e todos os jogadores precisam do mod.

Faça uma cópia do seu mundo antes de instalar ou trocar de versão. Se o mundo já existia, minérios, dungeons, biomas e cidades novos só aparecem em regiões que ninguém explorou ainda. Para ver Nevária inteira, com a borda do mundo, crie um mundo novo.

## Primeiros passos

1. Mate mobs e minere para ganhar XP. Ao subir de nível, aperte `K` e gaste os pontos.
2. Faça uma espada comum e teste o Redemoinho com `R`. Treine o parry com `V` contra um zumbi.
3. Com uma picareta de ferro, procure Mithril e Cristal de Mana nas cavernas.
4. Faça um cajado de Aprendiz. Ele só usa graveto, ametista e um item comum.
5. Com armas de Mithril e uma picareta de diamante ou Mithril, busque Oricalco e procure a Cripta Esquecida ou a Torre Arcana.
6. Para o norte, a uns 5.000 blocos do centro, fica Nevária: guildas, lojas e missões a partir do rank F.
7. Siga para o Nether e depois para o End. Cada dimensão tem minérios, dungeons e bosses mais fortes.

## Controles

| Ação | Tecla | Observação |
| --- | --- | --- |
| Abrir status | `K` | Nível, XP e pontos |
| Rolar | `Alt esquerdo` | Na direção em que você anda; parado, para a frente |
| Parry | `V` | Precisa de uma arma na mão principal |
| Habilidade da arma | `R` | Usa a arma da mão principal |
| Atacar com a segunda arma | Botão direito | Com uma arma de uma mão em cada mão |
| Conjurar magia | Botão direito | Com um cajado na mão |
| Roda de magias | Segurar `G` | Solte sobre a magia que quer usar |
| Velocidade extra | `J` | Um toque desliga ou liga; segurar e girar a roda do mouse muda o máximo, de 1x a 4x |
| Montaria | `H` | Um toque chama e monta, ou guarda; segurar abre o estábulo |
| Golpe da montaria | `Z` | Só montado |
| Abrir mochila | `B` | A da mão ou a primeira do inventário |
| Diário de missões | `L` | As missões que você aceitou |
| Grupo de amigos | `O` | Convites, vida do time e quem lidera |
| Pular a cena da carruagem | Segurar `Espaço` | Um pouco mais de um segundo |
| Trocar de magia rápido | Agachar e girar a roda do mouse | Passa para a próxima magia |

As teclas podem ser trocadas em Opções > Controles, na categoria do mod.

Na tela, o nível e o XP ficam no canto superior esquerdo. A energia e a habilidade ficam ao lado da barra de itens, com a mana logo acima. Se você usa a mão esquerda como principal, elas mudam de lado. Montado, o painel da montaria aparece no canto inferior esquerdo.

![Energia, mana e magia escolhida ao lado da barra de itens](imagens/hud.jpg)

### Vida

- **A sua:** é sempre uma fileira de 10 corações. A cada 10 corações a mais, a mesma fileira é coberta por outra cor: vermelho, laranja, verde, azul, roxo, rosa, turquesa e branco. Ao perder vida, a cor de cima vai embora e aparece a de baixo. Acima de 80 corações, as cores recomeçam no laranja. Com mais de 10 corações, o número, como 187/250, fica ao lado.
- **Corações extras**, como os da maçã dourada, aparecem em dourado na mesma fileira, depois da sua vida.
- **Veneno, decomposição e congelamento** mudam só a cor de cima.
- **Mobs, bandidos e outros personagens:** uma barra com números, como 45/120, aparece em cima de quem está ferido ou na sua mira, até 24 blocos. Quem está escondido não aparece, e moradores só mostram a barra se estiverem feridos.
- **Bosses:** os números ficam na barra no alto da tela.

![A fileira de corações e a vida dos mobs em números](imagens/vida.jpg)

Quando você acerta alguém, o dano de verdade, já depois das defesas do alvo, sai do corpo dele: branco no golpe comum, dourado no crítico e roxo na magia. No canto direito, em cima, o total vai somando enquanto você continua acertando e some depois de 3 s sem acertar. É só para ver: não muda nada na luta.

![O dano saindo do alvo e o total no canto](imagens/dano.jpg)

Tudo isso pode ser desligado em [Configuração](#configuração).

## Níveis e atributos

O nível máximo é 300 e cada nível dá 2 pontos. São 598 pontos para 900 vagas, então não dá para encher tudo. Morrer não tira nível nem pontos.

![Tela de status, aberta com a tecla K](imagens/status.jpg)

| Atributo | O que faz | Por ponto | Com 150 pontos (máximo) |
| --- | --- | --- | --- |
| Força | Dano corpo a corpo e das habilidades | +3,3% | +500% |
| Defesa | Divide o dano recebido, antes da armadura | +3,3% de resistência | -83% de dano recebido |
| Destreza | Velocidade de ataque e de andar e correr | +3,3% de ataque e +2% de passo | +500% de ataque e 4x a velocidade de andar |
| Vida | Corações | +0,8 | +120 (125 no total) |
| Magia | Mana e poder das magias | +3,3 de mana e +3,3% | +500 de mana e +500% de poder |
| Vigor | Energia máxima | +3,3 | +500 |

- Na tela de status, use `+` e `-` e depois **Confirmar**. Com `Shift`, cada clique muda 10 pontos.
- Depois de confirmar, só o **Orbe do Esquecimento** devolve os pontos. Ele devolve todos de uma vez.
- A Defesa não protege do vazio nem do comando `/kill`.

### Velocidade

Cada ponto de Destreza aumenta em 2% a velocidade de andar e correr. Com 150 pontos, você chega a 4x: uns 23 blocos por segundo correndo.

- **4x é o máximo de tudo somado**, com armadura e poções.
- Perto de um boss, até 48 blocos, o máximo é 2x.
- Se o terreno à frente ainda não carregou, a velocidade cai aos poucos e volta quando ele aparece.
- A partir de 1,5x, você sobe degraus de 1 bloco sem pular.
- A tecla `J` só mexe na velocidade da Destreza. O bônus de armadura e poções continua com ela desligada.
- A fome por bloco andado não muda, mas em 4x você anda mais e a barra desce mais rápido.

### Como ganhar XP

O XP do mod é separado do XP verde do jogo, que continua servindo para encantar.

- **Mobs:** metade da vida máxima mais o dano de ataque. Criaturas pacíficas valem um quinto disso. Ganha quem dá o golpe final e, em um [grupo](#grupo-de-amigos), os amigos por perto.
- **Bosses:** a mesma conta, multiplicada por 2. Os valores estão na seção de bosses.
- **Bestiário:** criaturas de página completa dão 10% a mais.
- **Missões da guilda:** de 100 no rank F a 5.000 no S, na entrega. A tabela está em [Guilda dos Aventureiros](#guilda-dos-aventureiros).
- **Pesca:** de 8 a 160 por peixe, conforme a raridade. Veja [Pesca](#pesca).
- **Minérios:** veja a tabela. Com toque suave não há XP, porque o próprio bloco cai.

| Minério | XP | Minério | XP |
| --- | --- | --- | --- |
| Carvão, cobre, quartzo | 3 | Cristal de Brasa | 22 |
| Ferro | 5 | Mithril | 25 |
| Redstone, lápis-lazúli | 6 | Oricalco, Sangrita | 30 |
| Ouro | 8 | Cristal Estelar | 35 |
| Cristal de Mana | 15 | Infernita | 40 |
| Diamante | 20 | Astralita | 45 |
| Esmeralda | 25 | Vazionita | 60 |

Para passar do nível `n` ao próximo, são `25 + 5 × n` de XP. No total, o nível 50 pede 7.350 de XP, o nível 100 pede 27.225 e o nível 300 pede 231.725.

## Grupo de amigos

Aperte `O` para ver quem está no jogo e chamar até 5 amigos: cabem 6 pessoas. Quem é chamado aceita na mesma tela ou pelo botão do chat, em até 2 minutos. O grupo continua quando alguém sai do jogo ou o mundo é fechado, e acaba quando sobra uma pessoa.

- **Vida do time:** cada amigo aparece embaixo do seu nível, com a vida, a distância e uma seta para ele. Todos aparecem no Atlas do Viajante.
- **XP:** a vitória de um vale para todos a até 96 blocos. Cada amigo a mais aumenta o total em 50%, e o total é dividido por igual: 75% para cada um em 2 pessoas, 67% em 3, 58% em 6. Quem já está no nível 300 não tira a parte de ninguém. O XP dos minérios é só de quem minera.
- **Golpes:** armas e magias não ferem os amigos nem os animais deles. Quem lidera pode ligar o dano, para duelos.
- **Quem lidera** tira pessoas e passa a liderança. Se sair do grupo, o mais antigo assume.

### Missões em grupo

No diário (`L`), aperte **Chamar grupo** em uma missão que ainda não começou. Quem aceita recebe a mesma missão, no mesmo lugar, e depois busca o próprio prêmio no balcão. Não importa o rank de cada um. Quando as missões andam juntas, o diário mostra "com" e o nome do amigo.

- O que um faz vale para quem está a até 96 blocos: vencer inimigos, resgatar, desenterrar e entregar uma encomenda. Nas missões de levar itens, cada um leva os seus.
- Nas caçadas com condição, cada um responde pela própria: se você beber a poção, só a sua não conta.
- A dungeon da missão é uma só para o grupo. Ganha quem estava dentro dela quando o boss caiu, e cada um tem o seu saque. A de quem faltou surge em outro lugar.
- Testes de rank e missões do trono são sempre individuais. Uma missão que você já pegou hoje não pode ser pega de novo pelo grupo, e a caçada lendária continua sendo uma por semana.

Pelo chat: `/grupo convidar`, `aceitar`, `recusar`, `expulsar` e `lider`, com o nome da pessoa, e `/grupo sair`.

## Combate

### Energia

Cada tipo de arma tem uma sequência de dois a quatro golpes diferentes, que recomeça depois de 1,5 s sem atacar. É só aparência: o dano é igual em todos. Se preferir a mão do jogo original em primeira pessoa, mude `golpesEmPrimeiraPessoa` para `false` em `config/minesla-client.toml`.

Rolar, aparar golpes e usar habilidades gasta energia. Você começa com 100. Depois de 1 segundo sem gastar, ela volta, do zero ao máximo em 6 segundos. No criativo nada gasta energia nem mana.

### Roll

O roll custa 25 de energia e anda cerca de 4 blocos. Nos primeiros 0,35 s, golpes, projéteis e explosões não acertam você. Ele não funciona na água, na lava, voando ou montado, e não evita queda nem fogo.

### Parry

O parry custa 15 de energia e defende o que vem pela frente.

- **Na hora certa** (primeiros 0,3 s): anula o golpe, devolve a energia e atordoa quem bateu por 2 s. Bosses ficam atordoados por 0,75 s, e o golpe deles é interrompido.
- **Vários golpes no mesmo parry:** todos são anulados e quem bateu de perto fica atordoado, mas a energia volta uma vez só.
- **Atrasado** (até 0,7 s): corta o dano pela metade.
- Projéteis também podem ser anulados, mas quem atirou não fica atordoado. Explosões são só reduzidas pela metade.

### Duas armas

Com uma arma de uma mão em cada mão, o botão esquerdo ataca com a principal e o direito com a secundária. Cada mão tem a sua recarga. A secundária causa 25% menos dano. Baús, portas e aldeões continuam funcionando com o botão direito.

São de uma mão: espadas, machados comuns, adagas, katanas, Machados de Guerra, Lâmina Arcana, Adaga do Ritual, Fragmento do Vazio e Presa Astral. Dá para misturar tipos.

![Duas armas em primeira pessoa](imagens/duas-armas.jpg)

### Habilidades das armas

A porcentagem é sobre o dano da arma, já com Força e encantamentos.

| Arma | Habilidade | Energia | Recarga | Efeito |
| --- | --- | --- | --- | --- |
| Espada | Redemoinho | 40 | 6 s | Três giros de 70% em volta |
| Adaga | Golpe das Sombras | 35 | 5 s | Aparece nas costas de um alvo a até 10 blocos e causa 260% |
| Katana | Corte Relâmpago | 40 | 6 s | Atravessa os inimigos e causa 170% em cada um |
| Machado de Guerra | Racha-Chão | 50 | 9 s | Fenda em linha reta que causa 170% e joga para cima |
| Martelo | Terremoto | 60 | 12 s | Até 190% em 6 blocos; atordoa por 2 s (bosses, 0,5 s) |
| Espada Gigante | Onda Cortante | 50 | 9 s | Onda de 160% que voa cerca de 18 blocos |
| Lança | Empalar | 40 | 7 s | Arrasta os inimigos com 110% e arremessa com mais 100% |
| Foice | Colheita | 45 | 8 s | Puxa, causa 160% e cura 5% da vida por alvo, até 25% |
| Machado comum | Quebra-Terra | 50 | 10 s | Salta e causa até 180% em 4 blocos |
| Tridente | Investida da Tempestade | 45 | 8 s | Avança com 120% e termina em uma descarga de 80% |

Espadas, machados e tridentes do jogo normal também têm habilidade.

![Terremoto, a habilidade do martelo](imagens/habilidade.jpg)

### Crítico

Cada acerto de arma, habilidade, magia ou flecha pode ser crítico. **Pular não faz mais crítico.** Todo mundo começa com 5% de chance e +50% de dano crítico, e **só os artefatos** aumentam os dois. A tela de status (`K`) mostra quanto você tem. Um golpe em área sorteia separado para cada alvo.

### Blocos quebrados

Habilidades pesadas e várias magias quebram o terreno. Baús e outros blocos com conteúdo, minérios, camas, portas, bancadas e blocos mais duros que ardosiabissal nunca quebram assim. Para desligar, veja a seção de configuração.

## Minérios

| Minério | Dimensão | Altura (Y) | Onde há mais | Picareta mínima |
| --- | --- | --- | --- | --- |
| Mithril | Overworld | -60 a 24 | Perto de -18 | Ferro |
| Cristal de Mana | Overworld | -48 a 48 | Perto de 0 | Ferro |
| Oricalco | Overworld | -64 a 0 | Perto de -32 | Diamante |
| Sangrita | Nether | 10 a 117 | Igual em toda a faixa | Diamante |
| Cristal de Brasa | Nether | 10 a 117 | Igual em toda a faixa | Diamante |
| Infernita | Nether | 8 a 40 | Igual em toda a faixa | Diamante |
| Astralita | End | 0 a 80 | Igual em toda a faixa | Diamante |
| Cristal Estelar | End | 0 a 80 | Igual em toda a faixa | Diamante |
| Vazionita | End | 0 a 60 | Igual em toda a faixa | Diamante |

- **Metais** caem em estado bruto. Derreta na fornalha ou no alto-forno para fazer barras. Eles fazem armas, ferramentas e armaduras.
- **Cristais** (de Mana, de Brasa e Estelar) caem prontos, de 1 a 3 por bloco. Eles fazem armaduras e melhoram cajados.
- Fortuna aumenta a quantidade dos dois.
- A picareta de Mithril vale como a de diamante; as dos outros metais, como a de netherita.
- Itens feitos de minérios do Nether e do End não queimam na lava.

## Armas e ferramentas

### Receitas das armas

`M` é a barra do metal, `/` é um graveto e `.` é um espaço vazio. O livro de receitas também mostra tudo quando você pega o material.

```
Espada     Adaga     Katana     Machado de Guerra
  M          M       . . M           M M M
  M          /       . M .           M / M
  /                  / . .           . / .

Martelo    Espada Gigante    Lança      Foice
M M M          . M M         . . M      M M M
M M M          . M M         . / .      . . /
. / .          / . .         / . .      . / .
```

Picareta, machado e pá usam as mesmas formas do jogo normal, com a barra do metal.

### Dano das armas

A tabela mostra o dano sem atributos nem encantamentos. Para comparar, a espada de diamante causa 7 e a de netherita, 8.

| Arma | Mithril | Oricalco | Sangrita | Infernita | Astralita | Vazionita |
| --- | --- | --- | --- | --- | --- | --- |
| Espada | 8 | 9 | 10,5 | 12 | 14 | 16 |
| Adaga | 5,3 | 6 | 7,05 | 8,1 | 9,5 | 10,9 |
| Katana | 7,5 | 8,5 | 10 | 11,5 | 13,5 | 15,5 |
| Machado de Guerra | 10,9 | 12 | 13,65 | 15,3 | 17,5 | 19,7 |
| Martelo | 15 | 16,5 | 18,75 | 21 | 24 | 27 |
| Espada Gigante | 13,1 | 14,5 | 16,6 | 18,7 | 21,5 | 24,3 |
| Lança | 8 | 9 | 10,5 | 12 | 14 | 16 |
| Foice | 10,3 | 11,5 | 13,3 | 15,1 | 17,5 | 19,9 |

| Arma | Mãos | Golpes por segundo | Alcance extra | Destaque |
| --- | --- | --- | --- | --- |
| Espada | Uma | 1,6 | 0 | Acerta também quem está ao lado |
| Adaga | Uma | 2,6 | -0,5 | A mais rápida |
| Katana | Uma | 1,9 | +0,25 | Acerta também quem está ao lado |
| Machado de Guerra | Uma | 1,0 | 0 | Desativa escudos |
| Martelo | Duas | 0,75 | +0,25 | Maior dano por golpe; desativa escudos |
| Espada Gigante | Duas | 0,95 | +1 | Acerta também quem está ao lado |
| Lança | Duas | 1,4 | +1,75 | Maior alcance |
| Foice | Duas | 1,15 | +0,75 | Acerta também quem está ao lado |

As armas aceitam os encantamentos de espada e os [do mod](#encantamentos). Conserte na bigorna com a barra do mesmo metal.

| Metal | Durabilidade | Velocidade das ferramentas |
| --- | --- | --- |
| Mithril | 1.400 | 8,5 |
| Oricalco | 1.900 | 9,5 |
| Sangrita | 2.300 | 10,5 |
| Infernita | 2.800 | 11,5 |
| Astralita | 3.300 | 12,5 |
| Vazionita | 4.000 | 13,5 |

## Armaduras

Os nove minérios fazem armadura, e cada um tem uma versão de Guerra (física) e uma Arcana (mágica). O núcleo usado na receita decide qual sai.

![Os nove conjuntos de Guerra](imagens/armaduras-guerra.jpg)

![Os nove conjuntos Arcanos](imagens/armaduras-arcanas.jpg)

Da direita para a esquerda: Mithril, Oricalco, Cristal de Mana, Sangrita, Infernita, Cristal de Brasa, Astralita, Vazionita e Cristal Estelar.

### Receitas das armaduras

`M` é a barra ou o cristal, e `N` é o núcleo.

```
Elmo       Peitoral    Calças      Botas
M M M      M N M       M M M       M N M
M N M      M M M       M N M       M . M
           M M M       M . M
```

- **Núcleo de Guerra:** um bloco de redstone no centro e 4 barras de ferro, em cima, embaixo e dos lados.
- **Núcleo Arcano:** um bloco de lápis-lazúli no centro e 4 fragmentos de ametista, em cima, embaixo e dos lados.
- **Trocar o foco:** na bancada de ferraria, junte a peça pronta e o outro núcleo, sem molde. Encantamentos e desgaste ficam.

### Proteção e bônus

Cada peça tem um bônus próprio, que vale mesmo sozinha:

- **Elmo:** dano de ataque, ou poder mágico nas Arcanas.
- **Peitoral:** corte de dano. É tirado do que sobra **depois** da Defesa e da armadura: um golpe de 10 com 20% de corte vira 8.
- **Calças:** velocidade de ataque e energia, ou mana.
- **Botas:** velocidade de andar, ou regeneração de mana.

| Minério | Proteção: Guerra / Arcana (4 peças) | Elmo | Peitoral | Calças | Botas |
| --- | --- | --- | --- | --- | --- |
| Mithril | 20 / 13 | +8% de dano / +5% de poder | 8% / 6% de corte | +5% de ataque e +40 de energia / +80 de mana | +4% de passo / +32% de regeneração |
| Oricalco, Cristal de Mana | 21 / 15 | +11% de dano / +7% de poder | 10,4% / 8% de corte | +7% de ataque e +60 de energia / +128 de mana | +6% de passo / +40% de regeneração |
| Sangrita | 23 / 16 | +14% de dano / +9% de poder | 12,8% / 10% de corte | +9% de ataque e +80 de energia / +176 de mana | +8% de passo / +48% de regeneração |
| Infernita, Cristal de Brasa | 24 / 17 | +17% de dano / +11% de poder | 15,2% / 12% de corte | +11% de ataque e +100 de energia / +224 de mana | +10% de passo / +56% de regeneração |
| Astralita | 25 / 19 | +20% de dano / +13% de poder | 17,6% / 14% de corte | +13% de ataque e +120 de energia / +272 de mana | +12% de passo / +64% de regeneração |
| Vazionita, Cristal Estelar | 27 / 20 | +23% de dano / +15% de poder | 20% / 16% de corte | +15% de ataque e +140 de energia / +320 de mana | +14% de passo / +72% de regeneração |

Para comparar, a armadura completa de diamante ou netherita dá 20 de proteção.

**O corte de dano somado nunca passa de 50%**, qualquer que seja a mistura de peças.

### Bônus de conjunto

Duas peças do mesmo minério e do mesmo foco dão o primeiro bônus. Com quatro, você ganha também o segundo e um poder. Dá para misturar: dois pares de conjuntos diferentes somam os dois primeiros bônus, mas ficam sem poder nenhum. O texto da armadura mostra em verde o que está valendo.

![O texto do elmo de Vazionita com o conjunto completo](imagens/conjunto.jpg)

| Guerra | 2 peças | 4 peças, também | Poder das 4 peças |
| --- | --- | --- | --- |
| Mithril | +10% de velocidade de andar | +10% de dano, 5% de corte | Roll, parry e habilidades gastam 25% menos energia |
| Oricalco | 8% de corte | +10% de dano, 6% de corte | Devolve 30% do golpe a quem bater de perto |
| Cristal de Mana | +80 de energia | +12% de dano, +80 de energia | Habilidades de arma causam +30% de dano |
| Sangrita | +25% de dano | +15 corações, 5% de corte | Cura 5% do dano que você causa |
| Infernita | O fogo apaga na hora, +10% de dano | +20% de dano, 6% de corte | Incendeia, e causa +25% em quem está em chamas |
| Cristal de Brasa | +15% de velocidade de ataque | +10% de velocidade de ataque, +12% de dano | +30% de dano em quem tem menos da metade da vida |
| Astralita | +15 corações | +15 corações, 10% de corte | Com menos de 40% da vida, recebe 40% menos dano |
| Vazionita | +30% de dano | 6% de corte | Todo 3º golpe é um crítico garantido |
| Cristal Estelar | 12% de corte | +15% de dano, 8% de corte | Um parry perfeito cura 10% da vida |

| Arcana | 2 peças | 4 peças, também | Poder das 4 peças |
| --- | --- | --- | --- |
| Mithril | +40% de regeneração | +10% de poder, +80 de mana | Magias gastam 20% menos mana |
| Oricalco | +10% de poder | +60 de mana, 8% de corte | Com menos de 40% da vida, recebe 30% menos dano |
| Cristal de Mana | +150 de mana | +8% de poder, +40% de regeneração | 25% do dano recebido sai da mana |
| Sangrita | +10 corações | +12% de poder, +10 corações | Cura 6% do dano que você causa |
| Infernita | O fogo apaga na hora, +8% de poder | +10% de poder, 5% de corte | Incendeia, e causa +25% em quem está em chamas |
| Cristal de Brasa | +16% de poder | +50% de regeneração, 4% de corte | Magias recarregam 25% mais rápido |
| Astralita | +80% de regeneração | +12% de poder, +150 de mana | Magias gastam 35% menos mana |
| Vazionita | +20% de poder | +150 de mana, 6% de corte | Toda 3ª magia sai com +50% de poder |
| Cristal Estelar | +300 de mana | +12% de poder, 6% de corte | 40% do dano recebido sai da mana |

A cura de cada golpe para em 3% da sua vida. O corte dos poderes também entra no limite de 50%. As armaduras de guarda dos reinos seguem as mesmas regras.

## Cajados e magias

Cada escola (Fogo, Gelo, Raio e Vazio) tem quatro cajados. Um cajado melhor conhece mais magias e deixa todas mais fortes.

| Cajado | Magias | Poder | Cristal da receita |
| --- | --- | --- | --- |
| Aprendiz | 2 | 100% | Fragmento de ametista |
| Adepto | 4 | 145% | Cristal de Mana |
| Mestre | 5 | 200% | Cristal de Brasa |
| Arquimago | 6 | 260% | Cristal Estelar |

### Receitas dos cajados

`C` é o cristal da tabela acima, `X` é o item da escola e `T` é o cajado anterior da mesma escola.

```
Aprendiz      Adepto, Mestre e Arquimago
. X C         . X C
. / X         . T X
/ . .         C . .
```

| Escola | Item do Aprendiz | Item dos níveis seguintes |
| --- | --- | --- |
| Fogo | Bloco de carvão | Vara de blaze |
| Gelo | Bloco de neve | Gelo azul |
| Raio | Bloco de cobre | Para-raios |
| Vazio | Pérola de Ender | Olho de Ender |

### Mana

Você começa com 100 de mana. Depois de 0,5 s sem conjurar, ela volta sozinha, do zero ao máximo em 30 s. Bônus de regeneração encurtam esse tempo.

Julgamento custa 110 e Buraco Negro custa 120. Para usar essas duas magias, coloque pelo menos 6 pontos em Magia ou vista uma peça Arcana.

![Roda de magias, aberta ao segurar G](imagens/roda-de-magias.jpg)

### Magias

O dano da tabela é multiplicado pelo poder do cajado e pelo seu poder mágico. As magias estão na ordem em que são liberadas.

| Fogo | Mana | Recarga | Dano | Efeito |
| --- | --- | --- | --- | --- |
| Bola de Fogo | 15 | 0,75 s | 11 | Explode, queima e abre um buraco |
| Passo Flamejante | 20 | 3 s | 6 | Avança deixando um rastro de fogo |
| Muralha de Chamas | 35 | 10 s | 4 a cada 0,4 s | Parede de fogo por 8 s |
| Lança Ígnea | 35 | 4 s | 24, e 12 na explosão | Atravessa os inimigos e explode na parede |
| Erupção | 50 | 10 s | 12 por explosão | O chão explode três vezes sob o alvo |
| Meteoro | 100 | 30 s | 45 | Uma rocha cai do céu depois de 1,4 s |

| Gelo | Mana | Recarga | Dano | Efeito |
| --- | --- | --- | --- | --- |
| Estilhaço | 12 | 0,6 s | 5 por lasca | Três lascas que deixam o alvo lento |
| Chão Congelado | 30 | 8 s | 3 a cada 0,75 s | Congela a água e prende quem pisar, por 8 s |
| Escudo Glacial | 40 | 20 s | Não causa | Por 12 s, corta 40% do dano, dá corações extras e congela quem bater |
| Prisão de Gelo | 45 | 12 s | 10, e 12 no fim | Prende por 3 s (bosses, 1 s) |
| Nevasca | 70 | 20 s | 5 a cada 0,5 s | Tempestade de neve por 8 s |
| Avalanche | 90 | 25 s | 30 | Atropela tudo à frente |

| Raio | Mana | Recarga | Dano | Efeito |
| --- | --- | --- | --- | --- |
| Faísca | 10 | 0,5 s | 8 | Rápida e barata |
| Investida Trovejante | 25 | 4 s | 12 | Avança ferindo quem está no caminho |
| Corrente de Raios | 35 | 5 s | 14 | Salta entre até 6 inimigos e perde 15% a cada salto |
| Campo Estático | 50 | 15 s | 6 a cada 0,6 s | Choques em até 5 inimigos por vez, por 8 s |
| Tempestade | 80 | 25 s | 16 por raio | Raios caem na área por 8 s |
| Julgamento | 110 | 30 s | 65 | Raio gigante depois de 1,4 s; atordoa |

| Vazio | Mana | Recarga | Dano | Efeito |
| --- | --- | --- | --- | --- |
| Esfera do Vazio | 18 | 1,25 s | 14 | Lenta; arranca blocos e puxa inimigos |
| Teleporte | 25 | 3 s | Não causa | Leva você até 16 blocos à frente |
| Atração | 30 | 7 s | 8 | Puxa os inimigos à frente, em até 14 blocos |
| Drenar Vida | 40 | 10 s | 3 a cada 0,2 s | Feixe de 2 s que cura você |
| Fenda | 65 | 15 s | 9 a cada 0,4 s | Rasgo no chão que puxa por 3,5 s |
| Buraco Negro | 120 | 35 s | 9 a cada 0,4 s, e 40 no fim | Suga inimigos e blocos por 6 s e explode |

O dano das explosões diminui longe do centro. Bosses não são puxados por Fenda e Buraco Negro.

![Meteoro](imagens/meteoro.jpg)

![Buraco Negro](imagens/buraco-negro.jpg)

## Artefatos

São 50 peças: 10 conjuntos de 5. Abra pelo botão **Artefatos** da tela de status (`K`). Dá para usar 5 ao mesmo tempo, um de cada tipo. Eles continuam equipados depois da morte.

| Peça | Status principal |
|---|---|
| Broche | Sempre corações, até +12 |
| Anel | Sempre dano (até +3) nos conjuntos de guerra, ou mana (até +200) nos de magia |
| Amuleto | Sorteado: dano, dano mágico, vida, mana ou energia em %, ou mana fixa |
| Bracelete | Sorteado: vida, mana, velocidade de ataque ou regeneração de mana em %, ou energia fixa |
| Relíquia | Sorteado: chance de crítico, dano crítico ou vida em %, ou corações |

O máximo de um status principal é 65%, com três exceções: 25% na chance de crítico, 40% na velocidade de ataque e os valores fixos. Nenhuma porcentagem de um artefato passa de 65%. As porcentagens de artefatos diferentes somam entre si; os seus pontos, o rank e o título multiplicam o resultado.

### Raridades

| Raridade | Nível máximo | Substatus | Vezes que um substatus cresce |
|---|---|---|---|
| Comum | 3 | 3, fracos | 1 |
| Raro | 5 | 3 ou 4 | 1 |
| Épico | 10 | 4 ou 5 | 3 |
| Lendário | 15 | 5, os mais fortes | 5 |

A cada 3 níveis, um substatus sorteado ganha o valor inicial de novo: 2% vira 4%, depois 6%, depois 8%. O `(3x)` ao lado mostra quantas vezes o valor inicial ele já vale.

### Onde encontrar

Só nos baús das dungeons de missão da guilda.

| Rank da dungeon | Quantos | Comum | Raro | Épico | Lendário |
|---|---|---|---|---|---|
| E | 1 | 70% | 30% | | |
| D | 1 ou 2 | 45% | 45% | 10% | |
| C | 1 ou 2 | 20% | 55% | 25% | |
| B | 2 ou 3 | | 55% | 45% | |
| A | 2 ou 3 | | 30% | 50% | 20% |
| S | 3 a 5 | | | 1 garantido | **2 a 4 garantidos** |

### Melhorar

Clique no nome de um artefato equipado e escolha:

- **Usar artefatos:** ponha até 5 na bandeja e gaste todos. Um comum dá 100 de XP, um raro 200, um épico 400 e um lendário 800, mais 80% do que já foi gasto nele. Os que não forem necessários ficam na bandeja.
- **Usar seu XP:** gasta o XP normal do jogo, um nível por clique.

Levar um lendário ao nível 15 pede 2.660 de XP. `Shift` + clique equipa, ou manda para a bandeja se o lugar já estiver ocupado.

### Conjuntos

Os bônus de 2 e de 4 peças somam. Dá para usar 4 de um e 1 solto, ou 2 e 2. Não existe bônus de 5 peças. Os cinco primeiros são de guerra e os cinco últimos, de magia.

| Conjunto | 2 peças | 4 peças |
|---|---|---|
| Crepúsculo | +15% de dano. | +10% de chance de crítico e +20% de dano crítico. |
| Tempestade | +12% de velocidade de ataque. | +15% de dano. Um crítico dá +25% de velocidade de ataque por 5 s. |
| Montanha | +20% de vida máxima. | +20% de vida máxima. Com menos da metade da vida, você causa +35% de dano. |
| Pacto de Sangue | +18% de dano crítico. | +15% de dano. Uma vez por segundo, um acerto cura 5% do dano causado, até 2 corações. |
| Caçador | +8% de chance de crítico. | +40% de dano contra quem está com mais de 70% da vida. |
| Oráculo | +15% de dano mágico. | +15% de dano mágico. Um crítico com magia devolve 12 de mana, até 2 vezes por segundo. |
| Maré | +25% de mana máxima. | +1% de dano mágico para cada 20 de mana máxima, até +35%. |
| Brasa | +18% de dano crítico. | Um crítico põe fogo no alvo por 4 s, e quem está em chamas leva +30% do seu dano. |
| Bosque Sagrado | +30% de regeneração de mana. | +15% de vida máxima, e você recupera 2% dela a cada 2 s. |
| Eco do Vazio | +25% de energia máxima. | Usar uma habilidade ou magia dá +25% de dano por 6 s. |

## Encantamentos

O mod tem 30 encantamentos próprios, além dos do jogo. Eles só vêm em livros: não aparecem na mesa de encantamentos. Junte o livro com o item na bigorna, e dois livros iguais do mesmo nível viram um do nível seguinte. Eles podem ficar no mesmo item que os encantamentos do jogo.

O livro mostra o que faz e onde vai. Em um item encantado, segure Shift para ver o efeito de cada um.

### Armas

Valem para as armas do mod, espadas, machados, arcos, bestas, tridentes e maças. Maestria pede uma arma com habilidade.

| Encantamento | Níveis | Efeito |
| --- | --- | --- |
| Sangria | I a V | O golpe deixa o alvo sangrando por 4 s: 6/12/18/24/30% do dano da arma por segundo. |
| Executor | I a V | +5/10/15/20/25% de dano em quem está com menos de 35% da vida. |
| Primeiro Golpe | I a III | +20/40/60% de dano em quem está com a vida cheia. |
| Caçador de Bosses | I a V | +3/6/9/12/15% de dano em bosses. |
| Roubo de Vida | I a III | Cura 2/4/6% do dano causado, até 1,5% da sua vida por vez, 2 vezes por segundo. |
| Fúria | I a V | Cada golpe seguido aumenta o dano, até +4/8/12/16/20% no décimo. Acaba depois de 3 s sem acertar. |
| Quebra-Armadura | I a III | Ignora 10/20/30% da proteção da armadura do alvo. |
| Fôlego | I a III | Acertar devolve 1/2/3% da energia máxima, até 4 vezes por segundo. |
| Maestria | I a III | A habilidade da arma recarrega 8/16/24% mais rápido. |

### Cajados

| Encantamento | Níveis | Efeito |
| --- | --- | --- |
| Poder Arcano | I a V | +4/8/12/16/20% de dano mágico. |
| Economia | I a V | Magias gastam 5/10/15/20/25% menos mana. |
| Conjuração Rápida | I a III | Magias recarregam 7/14/21% mais rápido. |
| Eco | I a III | 6/12/18% de chance de a magia sair de novo, com metade da força. Não vale para magias de movimento, escudo e feixe contínuo. |
| Sifão | I a III | Vencer um inimigo com magia devolve 4/8/12% da mana máxima. |
| Amplitude | I a III | Magias pegam uma área 10/20/30% maior. |

### Armaduras

Vitalidade, Reservatório e Resistência Arcana somam entre as peças: cada um no nível V nas quatro dá +20 corações, +100 de mana ou -40% de dano de magia. Nos outros, só conta a peça de maior nível. O corte de dano da armadura toda, com os bônus de conjunto, continua parando em 50%.

| Encantamento | Níveis | Efeito |
| --- | --- | --- |
| Vitalidade | I a V | Mais vida máxima, em corações: +1/2/3/4/5. Soma entre as peças. |
| Reservatório | I a V | +5/10/15/20/25 de mana máxima. Soma entre as peças. |
| Resistência Arcana | I a V | -2/4/6/8/10% de dano de magia. Soma entre as peças, mas a armadura toda nunca corta mais de 50%. |
| Contra-Ataque | I a III | +10/20/30% de dano por 3 s depois de um parry perfeito. |
| Passo Leve | I a III | Rolar gasta 12/24/36% menos energia. |
| Regeneração | I a III | Depois de 8 s sem lutar, recupera 1/2/3% da vida a cada 2 s. |
| Último Suspiro | I a III | Com menos de 30% da vida, ganha um escudo de 10/20/30% da vida máxima por 8 s. Uma vez por minuto. |

### Ferramentas e exploração

Garimpeiro vai em picaretas, Mercenário em armas e cajados, e Aprendiz em qualquer um deles e em ferramentas.

| Encantamento | Níveis | Efeito |
| --- | --- | --- |
| Garimpeiro | I a III | 10/20/30% de chance de os minérios do mod soltarem o dobro. |
| Aprendiz | I a V | +5/10/15/20/25% de XP do mod com o item na mão. |
| Mercenário | I a III | +10/20/30% de Coroas de quem as deixa cair. |

### Únicos

Têm um nível só, e cada item aceita apenas um deles.

| Encantamento | Vai em | Efeito |
| --- | --- | --- |
| Fênix | Peitorais | Salva você da morte com 40% da vida, uma vez por dia do jogo. |
| Ceifador | Armas | Vencer um inimigo solta uma onda com 60% do dano da arma em volta dele. |
| Meteoro | Armas | A cada 10 golpes, cai um meteoro com 100% do dano da arma, no máximo um a cada 3 s. Não quebra blocos. |
| Passo do Vazio | Botas | Rolar vira um teleporte de até 6 blocos. Não atravessa paredes. |
| Alma Gêmea | Armas, cajados, ferramentas e armaduras | O item continua com você quando morre. |

### Onde encontrar os livros

| Lugar | Chance de um livro |
| --- | --- |
| Baú comum de uma dungeon | 15% a 30% |
| Baú do tesouro de uma dungeon | 40% a 90% |
| Missão da guilda entregue, do rank F ao S | 4%, 8%, 12%, 16%, 22%, 30% e 40% |
| Boss de uma dungeon de missão rank A (só únicos) | 10% |
| Boss de uma dungeon de missão rank S (só únicos) | 25% |

Quanto mais difícil a dungeon ou a missão, maior a chance e melhor o nível do livro. Os únicos só vêm desses bosses. Nenhum encantamento mexe na chance ou no dano crítico, que são só dos [artefatos](#artefatos).

## Atlas do Viajante

O Atlas mostra o mundo inteiro em uma tela. Junte um mapa vazio, uma bússola e um Cristal de Mana na bancada, em qualquer posição, e abra com o botão direito.

- **O desenho:** tudo o que carrega em volta de você entra no mapa, mesmo sem o Atlas no inventário. O que você nunca viu fica cinza.
- **Dentro da cidade:** aproxime o mapa de uma cidade e aparecem um escudo verde na **guilda** e uma torre laranja no portão do **castelo**. Na capital aparecem sempre; nas outras cidades, depois da primeira visita. Passe o mouse para ver as coordenadas.
- **Mover:** arraste com o mouse. A roda do mouse, ou `+` e `-`, aproxima e afasta. **Eu** volta para onde você está.
- **Dimensões:** o mundo normal, o Nether e o End têm mapas separados, nos botões do alto.
- **Países e capitais:** as fronteiras dos quatro países e as capitais já construídas aparecem desde o começo.
- **Lugares:** cidades, bairros da capital e dungeons ganham uma marca quando você entra neles, e o nome aparece na tela. Passe o mouse sobre uma marca para ver o nome e a posição.

O desenho fica no seu computador, na pasta `minesla_atlas` do jogo, separado por mundo. As marcas ficam salvas no mundo, com o seu personagem.

## Bestiário

Um livro que se escreve sozinho conforme você mata. Junte um livro, um osso e uma carne podre na bancada, em qualquer posição, e abra com o botão direito. São 128 criaturas em 10 capítulos: mundo comum, Nether e End, os seis reinos, dungeons e bosses.

O progresso é do seu personagem, não do item: conta mesmo sem o livro no inventário e perder o livro não perde nada. O que você já matou antes desta versão também conta.

![A página do Lobo de Gelo completa](imagens/bestiario.jpg)

| Abates | O que aparece na página |
| --- | --- |
| Nenhum | Só a sombra da criatura |
| 1 | Nome, imagem, história, vida e ataque |
| Um quarto | Fraquezas |
| Metade | Drops, com quantidade e chance |
| Todos | Página completa: +10% de dano e de XP contra essa criatura, para sempre |

| Criatura | Abates para completar |
| --- | --- |
| Animais dos reinos | 8 |
| Monstros comuns | 20 |
| Mobs das dungeons | 15 |
| Os raros de cada reino | 5 (Baleia Estelar, 3) |
| Bosses do mundo | 3 |
| Bosses das missões e Warden | 2 |
| Dragão do Vazio | 1 |
| [Montarias](#montarias) | 1, e domar uma já conta |

Alguns monstros mais raros ou fortes do jogo pedem de 2 a 10. O número certo está em cada página.

- **Capítulo completo:** cada um dá +1% em todos os status, menos Defesa. Com os dez, são +10%.
- **Bosses** contam para todos os jogadores a até 48 blocos quando ele cai.

### Fraquezas

Toda criatura do livro tem duas. Acertar uma delas causa **+20% de dano** (+10% nos bosses) e solta faíscas azuis, mesmo antes de o livro contar qual é.

| Fraqueza | O que acerta |
| --- | --- |
| Fogo, Gelo, Raio, Vazio | Magias da escola |
| Corte | Espadas, katanas, machados, espadas grandes e foices |
| Perfuração | Lanças, adagas, floretes, tridentes e flechas |
| Impacto | Martelos, maças e porretes |

## Montarias

Cada reino tem uma criatura que você doma, evolui e usa para viajar e lutar. Todas são bem mais rápidas que correr a pé (5,6 blocos por segundo) e ficam guardadas com você: um toque em `H` chama a sua, já montado, em quase qualquer lugar.

| Montaria | Onde vive | O que come | Velocidade (nível 1 a 30) | Talento | Golpe (`Z`) |
| --- | --- | --- | --- | --- | --- |
| Lobo da Neve | Nevária | Carne de boi, porco, carneiro ou coelho | 14 a 23 | Corre por cima da água | **Bote Gelado:** salta e congela quem estiver em volta |
| Grifo da Tempestade | Trovália | Peixe | 13 a 22 | Pula alto, plana e bate as asas | **Rajada de Asas:** um vendaval que empurra quem estiver à frente |
| Raptor das Dunas | Solária | Frango, coelho ou ovo | 17 a 28 | A mais rápida em terra | **Investida do Sol:** dispara e queima todos no caminho |
| Cervo Lunar | Umbrália | Maçã, frutas silvestres ou cenoura | 14 a 23 | Sobe degraus de 2 blocos e deixa você enxergar no escuro | **Chifrada Lunar:** ergue os inimigos e cura você |
| Salamandra de Magma | Nether | Creme de magma, pó de blaze ou fungo carmesim | 12 a 20 | Anda sobre a lava e protege você do fogo | **Sopro de Brasas:** fogo em leque por um segundo |
| Arraia do Vazio | End, a mais de 1.000 blocos do centro | Fruta do coro | 11 a 20 | Voa | **Pulso do Vazio:** puxa os inimigos em volta e explode |

As velocidades são em blocos por segundo, correndo.

- **Encontrar:** ande pelo reino, fora das cidades. De vez em quando um aviso acima da barra de itens diz que há uma por perto. Vale também em mundos que você já tinha. Quem já tem uma daquela espécie encontra bem menos.
- **Domar:** dê a comida dela com o botão direito, umas 4 ou 5 vezes, até a confiança chegar a 100%. Cabem 12 no estábulo.
- **Evoluir:** ela ganha XP quando você viaja (1 a cada 10 blocos) e quando você vence alguém montado. O nível máximo é 30. Nos níveis 10 e 20 ela muda de forma. Cada nível dá velocidade, vida e força.
- **Viajar:** segure correr para ir na velocidade máxima; sem correr, ela vai a 60%. Barrancos de 2 blocos ela salta sozinha. Com muita [Destreza](#velocidade), a montaria continua pelo menos 25% mais rápida que você, até 30 blocos por segundo. Perto de um boss ela vai a no máximo 13, e diminui se o mundo ainda não carregou à frente.
- **Voar:** a Arraia segue para onde você olha, e o pulo sobe. Fora do End, o fôlego (barra azul) dura uns 20 segundos no nível 1 e 40 no nível 30, e volta quando ela pousa. O Grifo bate as asas enquanto você segura o pulo e plana ao descer.
- **Lutar:** montado, você usa armas, parry, cajados e o golpe da montaria. Rolar e as habilidades das armas só a pé. Correndo, ela também atropela quem estiver atacando você.
- **Se ela cair:** ninguém perde a montaria. Ela descansa por 2 minutos e volta com a vida cheia. Dar a comida dela cura.
- **Onde não entra:** dungeons, salas de boss e a arena da batalha final.

Segure `H` para abrir o estábulo, onde você escolhe qual usar, dá um nome ou solta uma delas.

## Mochilas

| Mochila | Espaços | Chips | Como fazer |
| --- | --- | --- | --- |
| Couro | 18 | 3 | Bancada de trabalho, receita abaixo |
| Mithril | 36 | 8 | Bancada de ferraria: mochila de couro, cristal de mana no lugar do molde e barra de mithril |
| Vazio | 54 | 20 | Bancada de ferraria: mochila de mithril, cristal estelar no lugar do molde e barra de vazionita |

`S` é linha, `L` é couro e `B` é baú.

```
S L S
L B L
L L L
```

Abra com o botão direito ou com a tecla `B`, que usa a mochila da mão ou a primeira do inventário. Com mais de uma mochila no inventário, as setas `<` e `>` no alto da janela (ou as setas do teclado) trocam de uma para outra; o item preso no cursor vai junto. Melhorar mantém os itens. Mochilas e caixas de shulker não entram em mochilas. Se você morrer, a mochila cai com tudo dentro e dura uma hora no chão. Sem chips, ela solta os itens se for destruída. Com algum chip, fogo e explosões não a destroem. A Mochila do Vazio não queima.

O campo **Buscar** (ou `Ctrl` + `F`) mostra só os itens com aquele nome. A roda do mouse rola quando nem tudo cabe na tela.

### Chips de melhoria

Os chips vão nos espaços à esquerda da mochila. Dá para repetir, e os efeitos somam. Os que têm aba ganham um botão à direita. Um chip não sai se algum item ficasse sem lugar, mas pode ser trocado direto por um melhor.

| Chip | O que faz | Níveis |
| --- | --- | --- |
| Pilha | Mais pilhas em cada espaço: +1 no inicial, até +12 no de vazionita | 12 |
| Espaço | +5 espaços no inicial, +9 no de pedra, +18 no de ferro, até +99 | 12 |
| Fornalha | Assa mesmo com a mochila fechada. Entradas: 1 a 12. Velocidade: 1,5 a 7 vezes. O carvão rende o mesmo de sempre | 12 |
| Ímã | Puxa itens do chão: 4 blocos no inicial, até 15 no de vazionita (32 somando vários). Agachar desliga | 12 |
| Filtro | 3 a 14 itens. O botão escolhe: só pegar estes, deixar no chão ou destruir | 12 |
| Cura | Com menos de 40% da vida, usa uma poção de cura, de regeneração ou bandagem. Espera de 60 a 5 segundos | 12 |
| Coleta | O que você pega vai para a mochila. O de diamante escolhe a que já tem o item, ou uma ao acaso | Inicial e diamante |
| Bancada | Usa o inventário, a mochila e os baús a até 10 blocos. Clique em uma receita da lista para montar | Diamante |
| Refeição | Come sozinho o que você deixar nele, assim que a barra de fome baixa. Entre várias comidas, escolhe a que desperdiça menos | Único |
| Organização | Botões para organizar por tipo ou por nome, e repete ao abrir | Único |
| Reposição | Completa a mão quando o item acaba e mantém flechas para o arco | Único |
| Alma Presa | A mochila continua com você depois da morte | Único |

O chip de Pilha também vale para a fornalha, a comida e as curas. O filtro vale para a coleta e o ímã de todas as suas mochilas, e nunca destrói itens encantados ou com nome. A bancada não usa baús de cidades, dungeons ou com cadeado alheio, nem baús de saque que ninguém abriu.

**Receita inicial:** tábuas nos cantos, couro dos lados e, no meio, linha (pilha), baú (espaço), fornalha, barra de ferro (ímã), papel (filtro), frasco (cura), vara de pesca (coleta), tigela (refeição), livro (organização), flecha (reposição) ou Núcleo Arcano (alma presa). A bancada leva diamantes nos cantos e uma bancada no meio.

**Subir de nível:** o chip anterior com 4 do material seguinte em volta: pedra, ferro, ouro, diamante, netherita (só 1 barra, em cima), mithril, oricalco, sangrita, infernita, astralita e vazionita. A coleta vai direto do inicial para o de diamante.

### JEI (opcional)

Com o mod JEI (Just Enough Items) instalado, a lista ao lado do inventário mostra todos os itens e receitas do Minesla. O JEI precisa de um segundo mod, o MezzConfig. Escreva `@minesla` na busca para ver só os itens daqui. Clique em um item para ver a receita e com o botão direito para ver onde ele é usado. O botão `+` da receita põe os ingredientes na mesa, e com Shift põe o máximo.

Na mochila, o `+` funciona com a aba da Bancada aberta e usa também a mochila e os baús por perto. Se a lista não couber ao lado das abas, diminua a escala da interface nas opções de vídeo.

## Móveis, enfeites e bebidas

São mais de 280 blocos, em duas abas do criativo: **móveis dos reinos** e **enfeites e bebidas**. As receitas aparecem no livro de receitas conforme você pega os materiais. A loja de construção de cada reino vende os móveis de lá, e a de comida vende bebidas, canecas, taças, pratos e barris.

Cada um dos seis reinos tem o seu estilo das mesmas 27 peças: cadeira, banqueta, banco, poltrona, trono, mesa, balcão, portinhola, estante, armário, cômoda, cama de casal, cortina, tapete longo, estandarte, vitral, lanterna de parede, lustre, candelabro, poste de luz, lareira, estátua, armadura de enfeite, biombo, floreira, vaso e cerca.

| Peça | Como usar |
| --- | --- |
| Cadeira, banqueta, banco, poltrona, trono | Botão direito senta, agachar levanta |
| Mesa, balcão, tapete, cortina | Juntam-se com os vizinhos do mesmo tipo; o balcão faz a curva |
| Cortina e portinhola | Botão direito abre e fecha; cortinas vizinhas abrem juntas |
| Estante, armário, cômoda, caixote | Guardam itens |
| Prato, suporte de armas | Botão direito com o item coloca; de novo, tira |
| Barraca de feira | Monte com postes, toldos (16 cores, com ponta e canto), balcão de feira e caixas de comida |
| Alvo de treino | Mostra os pontos da flecha e a distância |
| Boneco de treino | Mostra o dano do último golpe e o dano por segundo. Shift + botão direito com a mão vazia guarda |
| Quadro de missões | Dentro de uma guilda, abre as missões sem passar pelo balcão |
| Troféus | Um para cada um dos 19 bosses, que o soltam em 30% das vezes. Não têm receita |

### Bebidas

O botão direito bebe. **Shift + botão direito** coloca a caneca ou a taça na mesa; clicar nela bebe ali mesmo, e o copo vazio fica para encher de novo.

| Bebida | Copo | O que enche o barril | Efeito |
| --- | --- | --- | --- |
| Cerveja | Caneca | Trigo | Tempero (+5% de dano), 3 min |
| Hidromel | Caneca | Frasco de mel | Regeneração, 10 s |
| Sidra | Caneca | Maçã | Fôlego (+5% de energia), 3 min |
| Vinho tinto | Taça | Amoras doces | Lucidez (+5% de mana), 3 min |
| Vinho branco | Taça | Frutas brilhantes | Velocidade, 1 min |

O barril guarda 8 doses de uma bebida só, e cada ingrediente vale uma dose. Clique nele com o copo vazio para encher. Nas tavernas, cada dose custa 2 Coroas. Várias doses seguidas deixam tonto, e a tela balança por até 1 minuto. O Chá Quente e o Vinho de Amoras são feitos na bancada, também vão para a mesa e não deixam tonto.

## Pesca

![A barra da pesca, acima da hotbar](imagens/pesca.jpg)

Lance a vara e espere a boia afundar, como sempre. Ao puxar, em vez de o peixe vir na hora, aparece uma barra acima da hotbar.

- **Segure o botão direito** para levar a barra verde para a direita e **solte** para ela voltar para a esquerda.
- Com o peixe dentro da barra, a linha de baixo enche. Fora dela, esvazia. Cheia, você pescou; vazia, ele escapou.
- No primeiro segundo e meio a linha não esvazia, para dar tempo de achar o peixe.
- Se o peixe nunca sair da barra, é uma **pesca perfeita**: 50% a mais de XP, o dobro de XP verde e um peixe um pouco maior.
- Trocar de item ou se afastar demais solta a linha. Lixo, como botas velhas, sobe sem minigame.
- Destreza deixa a barra até 30% mais larga.

A cor do peixe na barra conta o que é antes de você ver: azul é comum, dourado é incomum, ciano é raro e roxo é lendário. Um baú é tesouro. Uma caveira é outra coisa.

### Peixes dos reinos

Nas terras de um reino, pouco mais da metade das fisgadas traz um peixe de lá; o resto é o do jogo normal. No Nether, a boia flutua na **lava** e só vêm os peixes de Cindária. No End, leve água: só vêm os de Estelária.

| Reino | Comum | Incomum | Raro | Lendário |
| --- | --- | --- | --- | --- |
| Nevária | Eperlano de Gelo | Truta Aurora | Lúcio de Cristal | Esturjão do Inverno |
| Trovália | Carpa de Cobre | Perca do Vendaval | Enguia do Trovão | Marlim da Tempestade |
| Solária | Tilápia das Dunas | Dourado do Oásis | Arraia-Miragem | Aruanã do Sol |
| Umbrália | Bagre do Lodo | Carpa Fantasma | Peixe-Lanterna dos Sonhos | Regaleco da Meia-Noite |
| Cindária (na lava) | Sardinha em Brasa | Baiacu de Magma | Garoupa de Obsidiana | Salmão Fênix |
| Estelária | Lambari-Estrela | Tetra-Cometa | Peixe-Lua da Nebulosa | Carpa Constelação |

| | Comum | Incomum | Raro | Lendário |
| --- | --- | --- | --- | --- |
| Chance entre os do reino | 52% | 30% | 14% | 4% |
| Tamanho | 15 a 35 cm | 25 a 60 cm | 60 a 120 cm | 140 a 260 cm |
| XP | 8 | 16 | 45 | 160 |
| Preço na loja de comida do reino dele | 4 | 10 | 40 | 180 |
| Fome | 2 | 3 | 6 | 12 |
| Efeito do reino | Nenhum | Nível 1 por 2 min | Nível 2 por 5 min | Nível 3 por 15 min e Regeneração II por 15 s |

O efeito é o das comidas daquele reino: Aconchego, Fôlego, Tempero, Lucidez ou Pele de Cinza. Os de Estelária dão Queda Lenta, sempre no nível 1. Os lendários só aparecem em água aberta, a mesma regra dos tesouros do jogo, e Sorte do Mar melhora a chance dos raros e lendários. O jogo guarda o maior tamanho que você já pescou de cada um e avisa quando você bate o recorde.

Peixe comum ou incomum na fornalha, no defumador ou na fogueira vira o **peixe grelhado** do reino: 8 de fome e o efeito no nível 2 por 5 min (Estelária, nível 1).

### O que mais mora lá embaixo

A partir do nível 30, em água aberta e longe das cidades, há 1% de chance de a linha puxar um boss, o [Almirante Afogado](#almirante-afogado). A chance sobe um pouco a cada peixe que você pesca e volta a 1% quando ele aparece. Não acontece no Pacífico. Se a linha escapar, ele não vem.

Para chamá-lo quando quiser, em qualquer nível, faça uma **Isca Abissal** (um peixe raro ou lendário, uma concha de náutilo e uma bolsa de tinta, em qualquer ordem) e segure-a com a vara na outra mão. A isca é gasta na fisgada.

## Dungeons

Há seis dungeons, duas por dimensão. As salas são sorteadas, então duas do mesmo tipo não ficam iguais. Para achar a mais próxima com comandos liberados, use o código da tabela, por exemplo `/locate structure minesla:forgotten_crypt`.

| Dungeon | Onde procurar | Código | Boss |
| --- | --- | --- | --- |
| Cripta Esquecida | Overworld, no subsolo de florestas, taigas, savanas, planícies, desertos, terras áridas e pântanos. Há uma entrada de pedra na superfície | `forgotten_crypt` | Rei Sepulcral |
| Torre Arcana | Overworld, em montanhas e colinas | `arcane_tower` | Arquimago Corrompido |
| Forja Infernal | Nether: descampado do Nether, floresta carmesim e deltas de basalto | `infernal_forge` | Colosso de Magma |
| Catedral das Cinzas | Nether: vale de areia das almas e floresta distorcida | `cathedral_of_ashes` | Sacerdotisa das Cinzas |
| Santuário do Vazio | Ilhas externas do End | `void_sanctuary` | Guardião do Vazio |
| Observatório Partido | Ilhas externas do End | `broken_observatory` | Serpente Astral |

![Cripta Esquecida](imagens/cripta.jpg)

![Torre Arcana](imagens/torre.jpg)

O Santuário do Vazio é todo fechado, com paredes e teto de obsidiana e púrpura, e uma escada leva à única porta. Até a versão 0.9.4 ele era de ilhas abertas ligadas por pontes. Os que já foram gerados continuam assim; para ver o novo, procure uma região do End que ninguém visitou.

![Santuário do Vazio](imagens/santuario.jpg)

### Andares

- **Cripta, Forja, Catedral e Santuário** têm 2 ou 3 andares, um embaixo do outro, com 24 a 28 salas cada, ligados por escadas em caracol. O boss fica no último.
- **Torre Arcana e Observatório** têm 4 ou 5 andares redondos, com 2,5 vezes a área que tinham, e o boss no topo.
- **Para não se perder:** uma luz sobre a porta e uma faixa no chão marcam o caminho direto até a escada seguinte, ou até o boss. Fora dele ficam os baús de tesouro, até 3 por andar.

Isso vale para as dungeons geradas depois da versão 0.11.0. As que já existem no seu mundo ficam do tamanho antigo.

### Salas trancadas

Nas torres, todo andar tranca quando você entra. Nas outras, trancam as salas de tesouro e cerca de 4 em cada 10 das comuns; as demais são só de passagem. Portões fecham todas as saídas, e só abrem depois que você vencer duas ondas de inimigos.

- Cada onda tem 3 inimigos. Nos andares das torres são 5, e 6 na última onda. Cada jogador extra na sala soma 1, até 4.
- Nas salas de tesouro, a última onda traz um campeão: maior e com o dobro da vida.
- A mensagem acima da barra mostra a onda e quantos inimigos faltam. Se a luta parar por 15 segundos, os que faltam brilham através das paredes; aos 30 segundos, voltam para o meio da sala.
- Enquanto está trancada, não dá para quebrar as paredes nem sair com pérola do Ender ou fruta do coro.
- Se todos morrerem ou saírem, a sala reabre em 3 segundos e a luta recomeça do zero na próxima visita.
- Quem ficou de fora entra na luta usando o portão (botão direito).
- Uma sala vencida fica aberta para sempre.
- No Pacífico as salas não trancam.

As salas trancadas só existem em dungeons geradas a partir da versão 0.5.0. Em um mundo antigo, procure uma região que ninguém visitou.

### Mobs das dungeons

Cada dungeon tem quatro mobs próprios. Eles anunciam os golpes, que podem ser desviados com roll, e os golpes corpo a corpo podem ser aparados. Ficam mais fortes conforme o seu nível: no 300, recebem um quarto do dano e causam o triplo.

| Dungeon | Mob | Vida | Dano | Como luta |
| --- | --- | --- | --- | --- |
| Cripta Esquecida | Soldado Sepulcral | 24 | 3,5 | Corta de perto |
| Cripta Esquecida | Coveiro | 34 | 5 | Corta com a pá e ergue lápides em linha |
| Cripta Esquecida | Alma Penada | 16 | 3 | Voa e lança almas que perseguem |
| Cripta Esquecida | Rastejante de Ossos | 18 | 3 | Morde e salta |
| Torre Arcana | Aprendiz Corrompido | 20 | 4 | Lança magias e cria runas no chão |
| Torre Arcana | Armadura Encantada | 40 | 5 | Corta e golpeia o chão |
| Torre Arcana | Grimório Vivo | 16 | 3 | Voa e dispara fogo e gelo |
| Torre Arcana | Homúnculo | 14 | 2,5 | Rápido, arranha de perto |
| Forja Infernal | Ferreiro Infernal | 46 | 7 | Martela e abre fissuras |
| Forja Infernal | Cão de Brasa | 28 | 6 | Morde e salta, põe fogo |
| Forja Infernal | Golem de Escória | 60 | 8 | Golpeia o chão e arremessa rochas |
| Forja Infernal | Fagulha Viva | 18 | 5 | Voa, dispara fogo e mergulha |
| Catedral das Cinzas | Acólito das Cinzas | 30 | 6 | Invoca pilares de fogo e dispara |
| Catedral das Cinzas | Flagelante | 34 | 6 | Rápido, com sequência de golpes |
| Catedral das Cinzas | Gárgula Carbonizada | 36 | 7 | Voa, mergulha e dispara fogo |
| Catedral das Cinzas | Incensário Andante | 42 | 6 | Morde e espalha cinzas |
| Santuário do Vazio | Sentinela do Vazio | 58 | 10 | Estoca de longe e corta |
| Santuário do Vazio | Olho Errante | 32 | 8 | Voa, com tiros que perseguem e em leque |
| Santuário do Vazio | Devorador | 48 | 10 | Morde e salta |
| Santuário do Vazio | Tecelão de Fendas | 40 | 8 | Abre fendas, dispara e se teleporta |
| Observatório Partido | Astrônomo Perdido | 38 | 8 | Faz cair estrelas e dispara |
| Observatório Partido | Autômato Celeste | 72 | 11 | Corta e golpeia o chão |
| Observatório Partido | Filhote de Serpente | 32 | 8 | Voa, mergulha e dispara |
| Observatório Partido | Caranguejo de Cristal | 52 | 9 | Pinça e chuva de estrelas |

Todos soltam materiais da dimensão deles.

A maioria das salas que trancam tem um baú, e algumas das de passagem também. Nas dungeons de salas, becos sem saída guardam o baú do tesouro. Nas torres, cada andar tem dois baús, e o tesouro fica do terceiro andar em diante.

### Baús

| Conteúdo | Baú comum | Baú do tesouro |
| --- | --- | --- |
| Itens normais da dimensão (ferro, ouro, comida, diamante...) | 3 a 5 vezes | 3 a 5 vezes |
| Barras e cristais do mod, 1 a 4 de cada vez | 1 a 2 vezes | 3 a 4 vezes |
| Núcleo de Guerra ou Arcano, 1 a 2 | 30% | Sempre |
| Arma ou armadura do mod, encantada | 20% | 80% |
| Cajado | Não | 50% |
| Orbe do Esquecimento | Não | 20% |
| [Livro com encantamento do mod](#encantamentos) | 15% a 30% | 40% a 90% |

Cada dungeon tem o seu próprio baú, que se abre de um jeito diferente: o sarcófago da cripta arrasta a tampa, o casulo da Tecelã se rasga, a bocarra goblin mostra os dentes. São 18 ao todo. Nas dungeons das missões, o da sala do boss é maior, brilha na cor do rank e se abre sozinho quando o boss cai. Quebre um baú para levá-lo para casa: ele guarda 27 pilhas, como um baú comum.

O cajado do tesouro é de Aprendiz no Overworld, Adepto no Nether e Mestre no End.

### Dungeons das missões

Doze dungeons não existem no mundo: elas só aparecem para quem pega a missão na guilda. São duas por rank, do E ao S, e a entrada surge perto do lugar marcado quando você chega.

| Rank | Dungeon | Boss | Vida | Dano base | O que esperar | Pontos e Coroas |
| --- | --- | --- | --- | --- | --- | --- |
| E | Mina Enferrujada | Capataz Enferrujado | 800 | 8 | Pedras que caem do teto e pedregulhos arremessados | 40 e 220 |
| E | Covil dos Goblins | Rei Goblin | 850 | 8 | Bombas, um salto esmagador e três homúnculos | 40 e 220 |
| D | Jardim Apodrecido | Matrona dos Fungos | 1.300 | 10 | Nuvens de esporos que ficam no chão e envenenam | 70 e 320 |
| D | Prisão dos Condenados | Carrasco Sem Cabeça | 1.400 | 11 | Puxa você com um gancho e arremessa a própria cabeça | 70 e 320 |
| C | Salão Congelado | Cavaleiro da Geada | 1.900 | 13 | Espinhos de gelo em linha e em anéis | 120 e 520 |
| C | Ninho de Seda | Tecelã Rubra | 1.800 | 12 | Teias que prendem os pés, botes e aranhas | 120 e 520 |
| B | Arsenal Abandonado | General de Ferro | 2.550 | 16 | Barragem de fogo e reforços na metade da vida | 200 e 850 |
| B | Templo Afundado | Sumo Sacerdote Abissal | 2.450 | 15 | Gêiseres e um redemoinho que puxa | 200 e 850 |
| A | Cidadela da Tempestade | Arauto do Trovão | 3.000 | 18 | Raios em linha e uma tempestade que segue você | 320 e 1.350 |
| A | Mansão Carmesim | Conde Carmesim | 2.900 | 17 | Cortes rápidos que o curam e poças de sangue | 320 e 1.350 |
| S | Relicário do Tempo | Relojoeiro Eterno | 3.400 | 20 | Ponteiros que varrem a sala e uma parada no tempo | 500 e 2.100 |
| S | Santuário do Eclipse | Serafim do Eclipse | 3.500 | 20 | Ondas de sombra, orbes e um eclipse na sala inteira | 500 e 2.100 |

- Cada guilda oferece uma dungeon por dia, do seu rank ou do anterior; a guilda central da capital oferece duas. Quem é rank F ainda não recebe nenhuma.
- Elas têm vários andares, um embaixo do outro, ligados por escadas em caracol. O boss fica no último. Quanto maior o rank, mais andares e mais salas:

| Rank | Andares | Salas por andar | Salas comuns que trancam |
| --- | --- | --- | --- |
| E | 2 | 4 | Todas |
| D | 3 | 8 a 10 | 80% |
| C | 3 a 4 | 14 a 18 | 65% |
| B | 4 a 5 | 21 a 25 | 55% |
| A | 5 a 6 | 28 a 32 | 45% |
| S | 5 a 8 | 33 a 44 | 40% |

- **Para não se perder:** uma luz sobre a porta e uma faixa no chão marcam o caminho direto até a escada seguinte, ou até o boss. Fora dele ficam os baús de tesouro, de um a cinco por andar.
- As salas que trancam funcionam como nas outras dungeons, e os mobs têm a força do rank. As que não trancam são de passagem e quase nunca têm baú. As de tesouro sempre trancam.
- Ninguém quebra paredes nem constrói lá dentro, para não cavar um atalho.
- **Quebra-selos:** na aba **Loja** do balcão da guilda. Use dentro da dungeon e nenhuma sala tranca mais até ela acabar; quem estiver lutando em uma é solto na hora. A luta com o boss continua igual. Em troca, os baús de tesouro que você ainda não ganhou ficam trancados. Um só serve para o grupo todo, é gasto no uso, e funciona em dungeons até o rank dele. Você compra até o seu rank:

| Rank | E | D | C | B | A | S |
| --- | --- | --- | --- | --- | --- | --- |
| Coroas | 150 | 220 | 350 | 570 | 900 | 1.400 |

- Do rank B em diante, os bosses são mais fortes que os seis bosses do mundo.
- **Quando o boss cai, a dungeon desmorona.** Uma cena mostra a sua fuga até o lado de fora. Segure Espaço para pular.
- O saque do boss e o do baú da sala dele aparecem em uma tela de baú. O que estava no chão e nos baús que você abriu vai junto. Os baús que ninguém abriu se perdem.
- O saque fica guardado: se fechar a tela, morrer ou sair do jogo, use o aviso no chat ou o comando `/saque`.
- O saque também traz [artefatos](#artefatos), melhores quanto maior o rank da missão, e pode trazer [livros de encantamento](#encantamentos).
- Em grupo, cada um que lutou recebe o próprio saque. A missão vale para quem a pegou.
- Se desistir da missão, a dungeon afunda depois que todos saírem. Depois da vitória, ela não volta e o altar não reacende.
- No Pacífico, ela não aparece.

### Ruínas menores

As ruínas não têm boss. Cada uma tem um baú comum e um gerador de mobs.

| Ruína | Dimensão | Código |
| --- | --- | --- |
| Santuário em ruínas | Overworld | `ruined_shrine` |
| Acampamento perdido | Overworld | `lost_camp` |
| Obelisco rachado | Nether | `cracked_obelisk` |
| Posto das cinzas | Nether | `ash_outpost` |
| Portal quebrado | End | `broken_gate` |
| Jardim de cristal | End | `crystal_garden` |

### Orbe do Esquecimento

Além de sair em baús do tesouro e de bosses, ele pode ser fabricado. `A` é fragmento de ametista, `O` é barra de ouro, `P` é pérola de Ender e `D` é diamante.

```
A O A
O P O
A D A
```

## Bosses

### Como a luta funciona

- Entre na sala do altar e espere 3 s. O boss aparece e a sala se fecha. Em grupo, entrem todos antes disso.
- Enquanto o boss não for vencido, nada na sala pode ser quebrado ou construído.
- O círculo no chão mostra onde o próximo golpe vai cair. Saia dele.
- Com metade da vida, o boss ruge, fica invulnerável por 2 s e ganha golpes novos.
- Se todos morrerem ou saírem, a sala reabre em 3 s e o boss volta com a vida cheia.
- Para lutar de novo depois de vencer, use um Núcleo Arcano no altar apagado.
- Jogue no Fácil ou acima. Na dificuldade Pacífica, os mobs das dungeons não aparecem e as salas não trancam.

Os bosses acompanham o seu nível, e o dano deles sobe mais depressa que ele: 6 vezes o dano base no nível 100, 13 vezes no 180 e 26 vezes no 300. A defesa deles é a mesma em qualquer nível seu: só o Arquimago Corrompido segura 20% do dano. Cada jogador a mais na sala aumenta a resistência em 50%. Não há limite de dano por golpe.

Para ter uma ideia, o Arquimago cai com uns 45 golpes no nível 40 (armadura e espada de Mithril), 14 no 100, 8 no 180 e de 1 a 3 com tudo no máximo. No nível 300, quem não põe pontos em Defesa cai em dois a quatro golpes: desvie.

| Boss | Vida | Dano base | XP | Armas que solta |
| --- | --- | --- | --- | --- |
| Rei Sepulcral | 960 | 8 | 976 | Ruína do Rei |
| Arquimago Corrompido | 840 | 7 | 854 | Olho do Arquimago, Lâmina Arcana |
| Colosso de Magma | 1.680 | 13 | 1.706 | Coração da Forja |
| Sacerdotisa das Cinzas | 1.380 | 11 | 1.402 | Ceifadora de Cinzas, Adaga do Ritual |
| Guardião do Vazio | 2.280 | 16 | 2.312 | Lança do Horizonte, Fragmento do Vazio |
| Serpente Astral | 2.040 | 14 | 2.068 | Duas Presas Astrais |
| Almirante Afogado | 2.100 | 14 | 2.128 | Âncora do Naufrágio |

Todo boss também solta de 12 a 27 barras e cristais da dimensão dele, 1 a 2 Núcleos Arcanos e 1 a 3 maçãs douradas. Há 50% de chance de vir um Orbe do Esquecimento. Quem tem duas armas solta uma delas ou, em cerca de um terço das vezes, as duas.

### Rei Sepulcral

![Rei Sepulcral](imagens/rei-sepulcral.jpg)

- **Golpes:** cortes de espadão, pancada que ergue uma fileira de lápides e lápides sob os jogadores.
- **Metade da vida:** salta sobre você, com um anel de lápides, e invoca 3 esqueletos.
- **Dica:** fique ao lado dele na pancada, porque as lápides sobem em linha reta para a frente.

### Arquimago Corrompido

![Arquimago Corrompido](imagens/arquimago.jpg)

- **Golpes:** orbes das quatro escolas que perseguem você, rajadas de três tiros, runas no chão e a lâmina que vai e volta.
- **Metade da vida:** uma espiral de runas em volta dele, e os orbes saem mais rápido.
- **Dica:** ele mantém distância e se teleporta quando você chega perto. Avance com roll, adaga ou Teleporte, e saia da runa que ele deixa.

### Colosso de Magma

![Colosso de Magma](imagens/colosso.jpg)

- **Golpes:** marretada que abre três fendas de lava, pedras em arco e salto com pilares de fogo.
- **Metade da vida:** pilares de fogo por toda a sala, e 5 pedras por arremesso em vez de 3.
- **Dica:** ele é o mais lento. Depois da marretada, entre pelos lados, fora das fendas.

### Sacerdotisa das Cinzas

![Sacerdotisa das Cinzas](imagens/sacerdotisa.jpg)

- **Golpes:** cortes de foice que deixam cinzas queimando, giro que persegue você, ondas de cinzas e três linhas de pilares de fogo.
- **Metade da vida:** faz um ritual que gasta 5% da vida dela e dá +30% de dano por 13 s.
- **Dica:** o ritual fica pronto em 3 s, e um atordoamento o interrompe: Terremoto, Prisão de Gelo ou Julgamento. Se ele terminar, afaste-se até passar.

### Guardião do Vazio

![Guardião do Vazio](imagens/guardiao.jpg)

- **Golpes:** estocada de longo alcance, fenda que suga, giro e a lança arremessada, que o leva até onde cair.
- **Metade da vida:** anéis de runas que se fecham no centro da sala e salto com runas em volta.
- **Dica:** a estocada é estreita. Um passo para o lado basta, e ela também pode ser aparada.

### Serpente Astral

![Serpente Astral](imagens/serpente.jpg)

- **Golpes:** mergulho com mordida, sopro de estrelas e chuva de estrelas.
- **Metade da vida:** enrola o corpo rente ao chão, apertando e abrindo o círculo.
- **Dica:** ela mira antes de mergulhar e não muda mais de direção. Desvie com um roll. Depois da mordida, ela rasteja cansada por quase 2 s, e essa é a melhor hora de bater. Acertar qualquer parte do corpo vale.

### Almirante Afogado

![Almirante Afogado](imagens/almirante.jpg)

Este não tem dungeon: ele sobe da água, ou da lava do Nether, na ponta da sua linha de [pesca](#pesca). Anda sobre a superfície e segue você também em terra firme.

- **Golpes:** cortes de âncora, um gancho que puxa você de longe, a âncora que cai e ergue uma fileira de gêiseres, bolas de canhão, gêiseres sob os jogadores e 3 afogados de reforço.
- **Metade da vida:** um redemoinho que suga e gira a âncora em volta, e uma salva de canhão do navio dele, que cai do céu.
- **Dica:** lute em terra, onde o seu roll rende mais, e saia dos círculos antes que os gêiseres subam. Se ninguém lutar com ele por 2 minutos, ele volta para o fundo.

### Armas dos bosses

Elas não têm receita. A durabilidade é 2.600, menos no Olho do Arquimago, que não gasta.

| Arma | Mãos | Dano | Golpes por segundo | Alcance extra | Conserta com |
| --- | --- | --- | --- | --- | --- |
| Ruína do Rei | Duas | 24 | 0,8 | +1,5 | Oricalco |
| Olho do Arquimago | Cajado | 6 | 1,4 | 0 | Não gasta |
| Lâmina Arcana | Uma | 15,5 | 1,7 | +0,5 | Mithril |
| Coração da Forja | Duas | 31 | 0,7 | +0,75 | Infernita |
| Ceifadora de Cinzas | Duas | 23 | 1,1 | +1,25 | Infernita |
| Adaga do Ritual | Uma | 12,5 | 2,6 | -0,25 | Sangrita |
| Lança do Horizonte | Duas | 20,5 | 1,35 | +2 | Vazionita |
| Fragmento do Vazio | Uma | 20,5 | 1,4 | +0,5 | Vazionita |
| Presa Astral | Uma | 14 | 2,6 | -0,25 | Astralita |
| Âncora do Naufrágio | Duas | 26 | 0,9 | +1,25 | Oricalco |
| Crepúsculo do Dragão | Duas | 38 | 1,2 | +1,5 | Vazionita |

| Arma | Habilidade | Energia | Recarga | Efeito |
| --- | --- | --- | --- | --- |
| Ruína do Rei | Ruína | 60 | 11 s | 160% em área e uma fileira de lápides de 80% |
| Olho do Arquimago | Olhar Arcano | 50 | 10 s | 8 orbes de 11 de dano, que crescem com a Magia |
| Lâmina Arcana | Lâmina Voadora | 40 | 6 s | 150% na ida e de novo na volta |
| Coração da Forja | Coração Partido | 60 | 12 s | 170% em área e três fendas de lava por 3 s |
| Ceifadora de Cinzas | Ceifa Ardente | 50 | 9 s | 150% em arco e cinzas queimando por 3,5 s |
| Adaga do Ritual | Pacto de Sangue | 20 | 20 s | Gasta 15% da vida; +40% de dano e de poder mágico por 12 s |
| Lança do Horizonte | Além do Horizonte | 45 | 9 s | 170% e leva você até onde a lança cair |
| Fragmento do Vazio | Rasgo no Ar | 50 | 11 s | 120% e uma fenda que suga por 3 s |
| Presa Astral | Bote Estelar | 40 | 6 s | Seis golpes de 45% e veneno de luz por 5 s |
| Âncora do Naufrágio | Ressaca | 55 | 11 s | Puxa quem está até 14 blocos à frente, cai com 170% em área e ergue três gêiseres de 70% |
| Crepúsculo do Dragão | Sopro do Vazio | 60 | 13 s | Um sopro de 20 blocos que segue a mira e atravessa todos, com 6 acertos de 62% |

O Olho do Arquimago também é um cajado do Vazio com as 6 magias e 300% de poder, mais que qualquer cajado feito. As Presas Astrais vêm em par: use uma em cada mão.

As armas dos bosses das missões seguem as mesmas regras e usam habilidades que você já conhece:

| Rank | Arma | Mãos | Dano | Golpes por segundo | Alcance extra | Habilidade | Conserta com |
| --- | --- | --- | --- | --- | --- | --- | --- |
| E | Picareta do Capataz | Duas | 19 | 1 | +0,5 | Racha-Chão | Mithril |
| E | Porrete Real | Duas | 25 | 0,75 | +0,5 | Terremoto | Mithril |
| D | Foice de Esporos | Duas | 16,5 | 1,4 | +1 | Colheita | Oricalco |
| D | Última Sentença | Duas | 28,5 | 0,8 | +0,75 | Racha-Chão | Oricalco |
| C | Gelo Eterno | Duas | 19 | 1,4 | +1 | Onda Cortante | Sangrita |
| C | Ferrão da Viúva | Uma | 12,5 | 2,6 | -0,25 | Golpe das Sombras | Sangrita |
| B | Estandarte de Guerra | Duas | 26 | 1,15 | +2 | Redemoinho | Infernita |
| B | Tridente das Marés | Duas | 23,5 | 1,3 | +1,75 | Empalar | Astralita |
| A | Quebra-Céu | Duas | 23,5 | 1,45 | +0,5 | Investida da Tempestade | Astralita |
| A | Florete Carmesim | Uma | 17 | 2,1 | +0,75 | Corte Relâmpago | Sangrita |
| S | Ponteiro dos Minutos | Duas | 34 | 1,1 | +1,75 | Além do Horizonte | Astralita |
| S | Lâmina do Eclipse | Duas | 27 | 1,5 | +1 | Rasgo no Ar | Vazionita |

O Ferrão da Viúva vem em par: use um em cada mão.

## Os reinos

O mundo novo tem 500.000 por 500.000 blocos, com o centro em 0, 0. Cada direção é de um país, com biomas, clima, cidades, bichos, comidas e armas próprios. O Atlas mostra as fronteiras e as capitais desde o começo. No meio, até uns 1.000 blocos do centro, fica o mundo normal do jogo.

| País | Direção | Clima | Capital | Rei ou rainha |
| --- | --- | --- | --- | --- |
| Nevária | Norte | Quase sempre neva | Coroa de Gelo | Rainha Isolda |
| Trovália | Leste | Chuva e raios, que só fazem luz e barulho | Alto Trovão | Rei Bastião |
| Solária | Sul | Nunca chove | Sol Dourado | Rei Azir |
| Umbrália | Oeste | Névoa e pouca luz | Véu da Noite | Rainha Morgana |

Há mais dois reinos fora do mundo normal, cada um com uma capital só: [Cindária](#cindária-o-reino-do-nether), no Nether, e [Estelária](#estelária-o-reino-do-end), no End.

Cada capital fica a uns 5.000 blocos do centro e mede cerca de 1.000 por 1.000 blocos: 16 bairros, 61 lojas, 5 guildas, banco, muralha e castelo. Em volta há cinco cidades menores, cada uma com 10 lojas, uma guilda e um lugar só dela.

**Para não se perder:** há placas nas praças, nas esquinas das avenidas, perto dos portões e nas curvas do caminho. A de cima diz em que bairro você está. A de baixo tem uma seta para o castelo, a guilda, o mercado e a estação; nas cidades menores, para a guilda, a estação e o lugar especial dali. A seta vale para quem está de frente para a placa: ↑ é seguir em frente e ↓ é voltar.

**As casas** são todas mobiliadas, com cozinha, sala e quarto. Os móveis mudam com o bairro, o país e o ofício da família: cozinheiros, estudiosos, caçadores, jardineiros, cervejeiros, artesãos e curandeiros.

| País | Cidades menores | Biomas |
| --- | --- | --- |
| Nevária | Minafria, Porto Branco, Serra dos Pinhos, Termas de Bruma, Pouso do Caçador | Bosque Boreal, Tundra de Cristal, Vale das Termas, Taiga Azul, Picos Congelados, Campo de Geada, Charco Gelado, Floresta Ancestral |
| Trovália | Cobrália, Torre dos Raios, Ventomoinho, Roda d'Água, Campo dos Cascos | Campos do Trovão, Planalto Prateado, Colinas do Vento, Mata de Cobre, Vale das Chuvas, Penhascos da Tempestade, Pradaria Alta, Bosque dos Raios |
| Solária | Pouso das Caravanas, Pirâmide do Rei, Vidraria, Porto das Pérolas, Areia Alta | Savana de Brasa, Dunas Vermelhas, Oásis, Cânion Dourado, Campos de Trigo, Mata Rubra, Deserto de Vidro, Costa das Palmeiras |
| Umbrália | Chapéu Rubro, Olho da Lua, Feira das Lanternas, Três Caldeirões, Raiz Antiga | Mata Violeta, Pântano da Névoa, Bosque de Cogumelos, Floresta Sussurrante, Vale das Lanternas, Charco Negro, Colinas dos Salgueiros, Jardim Noturno |

### Cindária, o reino do Nether

A capital **Bigorna Rubra** fica em 0, 0 no Nether, em uma caverna aberta com um lago de lava em volta. Quem reina é a **Rainha Rubra**. Chega-se por pontes e túneis nos quatro lados ou pelos portais da praça. Entre em um portal da praça e escolha o reino: Nevária, Trovália, Solária ou Umbrália. Você sai no centro da capital, de graça, mesmo que nunca tenha ido lá. A mesma tela tem a opção de voltar ao portal por onde você entrou no Nether. Se fechar a tela sem escolher, saia do portal e entre de novo. Não há dungeons por perto, e a taverna tem uma âncora de renascimento.

Nas lojas de armas, de armaduras e de ferramentas, segure uma peça e converse com o ferreiro:

| Serviço | Preço em Coroas | O que faz |
| --- | --- | --- |
| Conserto | De 5 a 180, conforme o desgaste | Deixa a peça como nova |
| Reforço | 260 por nível que o encantamento passa a ter | Sobe um nível no encantamento mais alto da peça, até um acima do máximo. Vale também para os encantamentos do mod, menos os únicos. Só uma vez por peça |

### Estelária, o reino do End

Não há mais dragão no End: Estelária o venceu e fez a capital **Pouso das Estrelas** em volta do esqueleto dele. Quem reina é o **Rei Orin**, que gosta de charadas. Você chega por uma ilha de entrada, onde o portal de volta está sempre aberto e fica o emissário. Uma ponte leva ao portão.

**Para passar do portão**, você precisa do título de Cavaleiro Honorário em pelo menos 2 dos outros 5 reinos. Não é preciso estar usando os títulos.

- Sem eles, a guarda avisa na ponte. Quem insiste, ou tenta entrar por cima da muralha, é atacado até sair do End ou morrer.
- Quem perde os títulos lá dentro tem 2 minutos para ir embora.
- Na primeira entrada, uma cena mostra a guarda abrindo o portão.

O que só existe lá:

- **Praça dos Portais:** quatro portais para as ilhas de fora, a partir de 100 de reputação. Há um portal de volta em cada pouso, aberto para todos.
- **Encantamento:** na loja de magia, por 450 Coroas, a peça na sua mão é encantada como em uma mesa de nível 30, sem gastar XP.
- **Bafo de dragão:** nas lojas de poções, 3 por dia.
- **Ovo do dragão:** presente do Rei Orin a quem chega a Lorde, com 12.000 pontos de experiência do jogo. Um por jogador.

**Mundos antigos:** se o Nether ou o End já foi visitado antes da versão 0.10.0, ele continua como estava, sem o reino. Um administrador pode recriá-lo com `/minesla recriar`.

### Moradores

Cada país tem 700 moradores e 175 guardas, com nome, profissão e três rotinas: um dia de trabalho, um de recados e um de folga, com padaria, lojas, praça, parque, visitas e taverna. A de cada um é sorteada a cada dia, e os guardas têm três rondas. As lojas abrem de dia; a guilda, o banco e a carruagem funcionam sempre. As lojas fecham à noite. Clique com o botão direito para conversar.

- Quem fere um morador é perseguido pelos guardas por 30 segundos. Um morador vencido volta no dia seguinte.
- As tavernas e guildas têm fregueses sentados às mesas, que mudam ao longo do dia. Eles também conversam.
- Dá para construir dentro das cidades: coloque blocos, camas, baús e portas onde houver espaço. Só se quebra o que um jogador colocou, seu ou de outro; o que é da cidade não quebra.
- Na cidade não dá para colocar fogo, ejetores, água nem lava, e as mudas não viram árvores. Pistões só movem blocos de jogadores.
- Uma cama sua funciona na cidade como em qualquer lugar. Em Cindária e Estelária ela explode, como sempre no Nether e no End.
- Na casa de um jogador, comprada ou ganha como Lorde, só o dono constrói e quebra, inclusive as paredes.

### Comprar uma casa

Toda cidade dos seis reinos tem um **corretor de imóveis** na praça central, ao lado da placa "Casas à venda". Clique nele para visitar as casas: a câmera gira por cima de cada uma, e as setas da tela (ou as teclas `←` `→`, `A` e `D`) trocam de casa. O primeiro clique em "Comprar" só pergunta; o segundo compra.

| Casa | Preço em Coroas |
| --- | --- |
| Casebre | 300 |
| Casa pequena | 700 |
| Casa com varanda | 1.000 |
| Casa comprida | 1.400 |
| Sobrado | 2.500 |
| Casa de três andares | 4.000 |
| Casa com torre | 6.000 |
| Casa nobre | 10.000 |
| Mansão | 30.000 |

- As capitais têm os nove tipos, com até 3 mansões. As cidades menores têm os tipos simples e, às vezes, uma mansão.
- Só são vendidas casas em que ninguém mora. A casa vem mobiliada, e o que há dentro é seu. Não há limite de casas por jogador.
- A mansão tem três andares no meio, duas alas de dois andares, jardim com fonte e piscina. Ela é erguida em um parque na primeira visita, inclusive em mundos antigos.
- Você recebe duas chaves da casa, uma para emprestar. A sua Chave Pessoal também abre a casa para quem a leva.
- Dentro do terreno, só você constrói e quebra, até 40 blocos acima do chão e 6 abaixo. A casa tranca para os outros, mas é uma tranca comum: gazua, magia e Força abrem. Para fechar de vez, tranque a porta e os baús com a Chave Pessoal.
- As casas compradas aparecem no Atlas. Durante a visita nada fere você, e ao sair você volta para onde estava. Não dá para visitar no meio de uma luta.

### Bolsos e roubos

Cada morador leva coisas no bolso: a chave de casa, se ela tiver tranca, Coroas, algo do ofício e, às vezes, um [item utilitário](#itens-utilitários). O bolso enche de novo em 3 dias.

| Jeito | Como | Reputação |
| --- | --- | --- |
| Furtar | Pelas costas, agachado e de mãos vazias, clique na pessoa. Cada coisa que você pega é uma tentativa | Nada, se ninguém perceber |
| Ameaçar | Agachado, com uma arma na mão, clique na pessoa. Ela entrega tudo e foge | -15 |
| Ser visto roubando | A vítima percebe, ou alguém por perto está olhando | -25, e os guardas atacam |

- O risco de a vítima perceber é de 30% por coisa. A Destreza no máximo tira 20 pontos, as Botas de Feltro tiram 8 e estar invisível tira 15. Guardas são mais atentos: 15 a mais.
- Guardas e quem tem lugar fixo, como lojistas, não cedem a ameaças: chamam a guarda. Governantes e emissários não podem ser roubados.

### Trancas

Parte das casas fica trancada, e as lojas trancam à noite. Os baús e guarda-roupas usam a mesma fechadura da casa. Uma tranca aberta fica assim até o amanhecer.

| Abre com | Porta comum | Baú e guarda-roupa | Tranca mágica |
| --- | --- | --- | --- |
| A chave, em qualquer lugar do inventário | Sim | Sim | Sim |
| Gazua na mão: 45% de chance, até 90% com a Destreza no máximo. Se errar, quebra | Sim | Sim | Não |
| Chave Arcana na mão | Sim | Sim | Sim |
| Cajado na mão, 50 pontos de Magia e 60 de mana | Sim | Sim | Sim |
| Força, agachado e de mãos vazias | 100 pontos | 150 pontos, o máximo | Não |

- A chave diz de quem é e onde fica a porta. As trancas mágicas são mais comuns nos bairros nobres e arcanos; à noite, as lojas de magia e de joias também usam uma.
- Arrombar com Força faz barulho: quem estiver por perto ouve, mesmo de costas. Abrir os móveis dos outros à vista de alguém também conta como roubo.
- O que há nos móveis volta em 3 dias.
- O **Cadeado** tranca uma porta ou um baú seu; só você abre, ou quem tiver uma chave sua. Agache e clique de mãos vazias para tirar. Ele cede a gazuas, magia e Força, como uma tranca comum.

### Chave Pessoal

Tranca o que é seu, na cidade ou fora dela: portas, alçapões, porteiras, baús, barris, fornalhas, caixas de shulker e os móveis que guardam coisas.

- **Trancar:** com a chave na mão, clique no que quer trancar. Na primeira vez, a chave em branco ganha o seu id e passa a se chamar "Chave de" e o seu nome.
- **Abrir:** você abre o que trancou mesmo sem a chave. Qualquer jogador que leve uma chave com o seu id no inventário abre tudo o que você trancou, inclusive portas de ferro.
- **Dar uma chave a alguém:** clique com outra chave em branco em algo que você já trancou. Ela ganha o seu id, e você a entrega.
- **Destrancar:** agache e clique com a sua chave ou de mãos vazias. Só o dono destranca de vez.
- Sem a chave, nada abre: nem gazua, nem Chave Arcana, nem magia, nem Força. Ninguém quebra o que está trancado, explosões e funis não passam, e alavancas não abrem a porta. As paredes em volta não ficam protegidas.
- Dentro da cidade, você só tranca o que um jogador colocou ou o que fica na sua casa.

### Itens utilitários

São vendidos na loja de utilidades (`Utilidades`); nas cidades de mundos antigos, que não têm essa loja, estão nas de ferramentas, viagem, caça, poções e magia. Também podem ser feitos na bancada ou roubados.

| Item | O que faz | Preço | Receita |
| --- | --- | --- | --- |
| Gazua | Abre trancas comuns | 30 | Pepita e barra de ferro (rende 3) |
| Cadeado | Tranca uma porta ou baú seu | 25 | 5 pepitas e 1 barra de ferro |
| Chave Pessoal | Tranca suas coisas e abre as de quem tem o id dela | 40 | 2 pepitas e 1 barra de ferro (rende 2) |
| Bomba de Fumaça | Você some por 6 s e quem o perseguia desiste, menos bosses | 35 | Pólvora entre 2 papéis (rende 2) |
| Estalinho | Todos perto de onde você mira olham para lá por 7 s | 16 por 2 | Pólvora e linha (rende 4) |
| Bandagem | Cura 20% da vida, com espera de 10 s | 24 por 2 | Linha entre 2 papéis (rende 2) |
| Botas de Feltro | Agachado, você anda mais rápido e é mais difícil perceberem um roubo | 140 | 2 lãs cinza e 2 couros |
| Gancho de Escalada | Puxa você até o bloco na mira, a até 28 blocos | 180 | 3 barras de ferro, 1 graveto e 1 laço |
| Pergaminho de Retorno | Segure por 3 s para voltar à cama. Não funciona perto de bosses nem nas dungeons da guilda | 60 | Pérola do Ender entre 2 papéis (rende 2) |
| Kit de Reparo | Conserta 30% do item da outra mão | 90 | 3 couros, 2 barras de ferro e 1 de Mithril |
| Chave Arcana | Abre qualquer tranca, uma vez | 380 | Núcleo Arcano e barra de ouro (rende 2) |

### Coroas e lojas

A moeda se chama **Coroa** e vale em todos os reinos. O saldo aparece acima do inventário e não se perde ao morrer. Você ganha Coroas em missões e vendendo coisas; cada loja compra só o que combina com ela. Cada item tem um limite de trocas por dia, que volta ao amanhecer. Clique para trocar uma vez ou use Shift para trocar o máximo.

| Só em | Armas | Guarda (cada peça) | Comidas | Cajado (180) |
| --- | --- | --- | --- | --- |
| Nevária | Presa de Gelo (400), Alabarda da Geleira (520) | 220 a 400 | Ensopado do Norte, Chá Quente, Pão de Mel | Gelo |
| Trovália | Agulha da Tempestade (410), Lança do Raio (500) | 210 a 380 | Torta de Carne, Suco de Frutas, Queijo Prateado | Raio |
| Solária | Cimitarra Solar (420), Glaive de Brasa (540) | 220 a 390 | Espetinho, Arroz Temperado, Doce de Tâmara | Fogo |
| Umbrália | Presa da Noite (400), Foice Umbral (520) | 220 a 390 | Sopa de Cogumelos, Vinho de Amoras, Geleia Roxa | Vazio |
| Cindária | Lâmina de Cinza (430), Malho da Forja (560) | 230 a 410 | Carne na Brasa, Pimenta Recheada, Pão de Carvão | Fogo |
| Estelária | Florete Astral (450), Foice do Eclipse (580) | 240 a 420 | Fruta Estelar, Néctar, Bolo Lunar | Vazio |

Cindária também vende molde de netherita (700), âncora de renascimento (220) e creme de magma. Estelária vende élitros (3.200), foguetes, cargas de vento, baú do Ender e casco de shulker.

Em todos: Atlas do Viajante (60), mochila de couro (120), Cristal de Mana (20), Núcleo Arcano (350), ferramentas, poções, blocos e produtos da fazenda e da caça. A loja de joias troca ouro, esmeraldas e diamantes.

### Preços vivos

Uma seta mostra quanto o preço está acima ou abaixo do normal. Ele muda no máximo 30%, por dois motivos:

- **Falta ou sobra no país.** Madeira de pinheiro é barata em Nevária e cara em Solária; trigo é barato em Solária e caro em Umbrália. Vale a pena levar mercadoria de um país para outro, dentro do limite de cada dia.
- **O que é negociado.** Vender muito de um item derruba o preço dele naquele país; comprar muito o levanta. Todo dia o preço volta 5 pontos na direção do normal.

Ouro, esmeraldas e diamantes não mudam de preço. Comprar e revender o mesmo item nunca dá lucro, nem entre países: o ganho está no que você colhe, minera ou caça.

### Banco

Há um banco na praça central de cada capital, e a conta é a mesma em todas. O dinheiro guardado rende 1% por dia do jogo, até 100 Coroas por dia, mesmo se você não passar lá.

O banqueiro também troca Coroas da carteira por moedas de verdade, para dar a alguém ou guardar em um baú: a **Coroa** vale 1 e o **Saco de Coroas** vale 100. Use a moeda para devolvê-la à carteira; agachado, vai uma de cada vez.

### Guilda dos Aventureiros

Fale com quem atende no balcão. Cada guilda oferece 3 missões por dia, das 24 que o país tem, uma [dungeon](#dungeons-das-missões) e contratos de caça. Você pode ter 5 abertas e receber 6 prêmios por dia em cada reino, e pode entregar em qualquer guilda do reino que deu a missão. Os itens de uma entrega podem estar no inventário, guardados em uma mochila que você carrega ou prontos no chip de Fornalha dela; o inventário é usado primeiro. Os lugares aparecem no diário (`L`) e no Atlas. As missões de Cindária e Estelária que têm cenário, como acampamentos e testes de rank, acontecem no mundo normal, perto de outro reino; o diário avisa em qual mundo é.

| Rank | Missões | Pontos por missão | Coroas | XP |
| --- | --- | --- | --- | --- |
| F | Três entregas simples e duas caçadas | 10 | 60 | 100 |
| E | Encomendas na cidade e em outra cidade, cozinhar duas comidas do país e caçar | 20 | 100 a 160 | 250 |
| D | Resgate, acampamento de bandidos, caçada e uma entrega grande | 35 | 150 | 500 |
| C | Tesouro enterrado, fortaleza de bandidos, o monstro raro do país e um boss do mundo normal | 60 a 90 | 250 a 400 | 900 |
| B | Dois monstros raros, um covil de feras e um boss com condição | 100 a 130 | 400 a 550 | 1.500 |
| A | Dois bosses com condição e uma expedição a outro país | 160 | 500 | 2.500 |
| S | Uma caçada lendária em três etapas, uma vez por semana do jogo | 300 | 1.000 | 5.000 |

O XP é o do mod e vem na entrega. Dungeons e contratos pagam o mesmo XP do rank deles; as missões do trono e os testes de rank não dão XP.

A condição do boss muda em cada país: em Nevária, não beber poção; em Trovália, vencer em menos de 5 minutos; em Solária, não conjurar magia; em Umbrália, não comer nem beber; em Cindária, não beber poção; em Estelária, não conjurar magia. O que os chips da mochila comem ou bebem por você também conta. Vale do momento em que o boss aparece até o golpe final, que precisa ser seu.

Com os pontos certos, faça o **teste de rank**: uma luta sozinho, com tempo contado. Se falhar ou morrer, é só pedir de novo. O rank vale em todos os reinos e nunca cai.

| Rank | Pontos | Bônus em todos os status | Coroas por missão |
| --- | --- | --- | --- |
| E | 100 | +10% | +5% |
| D | 300 | +20% | +10% |
| C | 700 | +35% | +15% |
| B | 1.500 | +50% | +20% |
| A | 3.000 | +75% | +25% |
| S | 6.000 | +100% | +30% |

O bônus do rank e os dos títulos em uso se somam e valem **por cima** do que os seus pontos já deram, então passam do máximo de +500%. Quem tem 125 corações e chega ao rank S fica com 250. Título nunca aumenta a Defesa. A velocidade de andar continua parando em 4x. A tela de status (`K`) mostra o bônus em verde ao lado de cada atributo.

#### Vender na guilda

A aba **Vender** compra minérios e armas. Os limites são de cada guilda e voltam a cada 7 dias do jogo.

| | Cidades menores | Capital (5 guildas) |
| --- | --- | --- |
| Minérios | Qualquer quantidade, até 256 dos mais baratos, 128 dos comuns e 64 dos mais raros, de cada um | Só em lotes de 3 ou 4 packs (192 ou 256), até 3 lotes de cada minério |
| Armas | Uma ou mais, até 10 no total | Só 10 por vez, até 3 lotes |
| Armas de boss | Não compram | Uma por vez, até 3 |

- **Por pack de 64:** carvão 44, ferro 90, ouro 360, esmeralda 600, diamante 2.400, Mithril 700, Oricalco 1.700, Sangrita 2.600, Infernita 3.400, Astralita 4.600, Vazionita 6.000. Minério bruto vale um pouco menos.
- **Armas de boss:** de 500 a 2.600 Coroas, conforme a força; o Crepúsculo do Dragão, 6.000. Arma gasta vale menos.
- Armas na barra de atalhos, encantadas ou com nome nunca são vendidas, nem os presentes dos reis.

### Carruagem

Fale com o cocheiro da estação ou de um dos portões. Dentro da capital a viagem custa 5 Coroas; até outra cidade que você já visitou, 10 mais 1 a cada 40 blocos. A cena dura uns 10 segundos. Não dá para viajar em combate.

### Reputação

Cada reino tem a própria opinião sobre você, de -300 a 1.000. A tela de títulos, no menu de atributos (`K`), mostra os seis números.

| Reputação | Posição | O que muda |
| --- | --- | --- |
| Abaixo de 0 | Procurado | Os guardas atacam e as lojas, a guilda e o castelo não atendem |
| 0 | Forasteiro | Tudo normal |
| 100 | Amigo | 10% de desconto nas lojas e as missões do trono |
| 300 | Cavaleiro Honorário | Cerimônia no castelo e um presente de 200 Coroas |
| 700 | Lorde | Uma casa na capital, onde só você constrói |

| Sobe | Desce |
| --- | --- |
| Missões da guilda: de 4 (rank F) a 70 (rank S) | Ferir alguém: 5 |
| Missões do trono: 30 a 60 | Tentar ferir o rei ou a rainha: 30 |
| Vencer bandidos: 1 cada, até 10 por dia | Vencer um morador: 40 |
| Boa resposta à pergunta do dia no castelo: 5 | |
| Vencer um aventureiro em duelo: 5, uma vez por dia com cada um | |

Se for procurado, fale com o **emissário**, do lado de fora do portão da capital. Ele aceita uma multa de 2 Coroas por ponto ou até 3 entregas por dia, que valem 50 pontos cada e podem sair da mochila. O tempo também perdoa 10 pontos por dia, até zero.

### Reis e rainhas

Vá até o trono, no castelo da capital. Você pode conversar, responder à pergunta do dia e, a partir de 100 de reputação, receber as **missões do trono**: cinco por reino, que contam uma história. A última dá uma arma que não existe em outro lugar.

| Reino | Arma da história |
| --- | --- |
| Nevária | Juramento do Inverno |
| Trovália | Martelo do Bastião |
| Solária | Sabre do Meio-Dia |
| Umbrália | Último Segredo |
| Cindária | Obra-Prima da Rainha |
| Estelária | Resposta sem Pergunta |

As entregas e a cerimônia são cenas. Segure Espaço para pular.

### Títulos

Você guarda todos os títulos que ganhar e usa **até 2 ao mesmo tempo**. Os bônus deles se somam, e os dois aparecem acima do seu nome. Se pôr um terceiro, sai o mais antigo. Nenhum título dá Defesa.

| Título | Como ganhar | Bônus |
| --- | --- | --- |
| Amigo, Cavaleiro Honorário e Lorde de cada reino | 100, 300 e 700 de reputação | +10%, +20% e +50% em todos os status, menos Defesa |
| Caçador de Recompensas | 20 contratos | +30% de Força |
| Inimigo Público | Ser procurado em 3 reinos | +30% de Destreza |
| Protetor das Caravanas | Salvar 10 caravanas | +30% de Vigor |
| Senhor das Dungeons | Vencer os 6 bosses | +45% em todos os status, menos Defesa, e +2 corações |
| Herói dos Seis Reinos | Vencer o [Dragão do Vazio](#a-batalha-final) | +30% em todos os status, menos Defesa, e +4 corações |

Quem fica procurado em um reino perde os títulos dele. **Inimigo Público** é diferente: depois de ganho, fica para sempre, mesmo que todos perdoem você.

### Aventureiros

Vinte aventureiros vivem no mundo, do nível 12 ao 300. Eles pegam trabalhos, enfrentam dungeons, voltam à guilda mais próxima e às vezes só passeiam, mesmo longe de você e enquanto você dorme. Depois da primeira conversa, cada um aparece no Atlas com o que está fazendo.

| Nível | Quem |
| --- | --- |
| Iniciantes | Nilo (12), Pipa (18), Tomas (24), Jade (32), Orlo (40) |
| Experientes | Bruna (52), Kasim (60), Helga (68), Lena (78), Dario (88), Yrsa (98) |
| Veteranos | Magnus (115), Sibila (135), Rufo (155), Safira (178), Edgar (205) |
| Lendários | Freya (230), Otto (255), Zaira (278), Vesper (300) |

Eles seguem a mesma escala de vida que você: de 64 no nível 12 a 640 no 300, sem contar a armadura. **Entre jogadores e contra aventureiros e procurados, todo dano cai pela metade.**

Cada um tem o corpo do tamanho do seu e acessórios próprios em 3D, como capa, capuz, chapéu, ombreiras ou aljava. Dá para reconhecer de longe: Zaira tem um halo dourado e Yrsa, orelhas de lobo no capuz. Os procurados também têm os deles.

Converse para:

- **Negociar.** Veja abaixo.
- **Descobrir uma dungeon.** Uma por dia; ela vai para o Atlas.
- **Pegar uma missão.** Uma por dia, paga em qualquer guilda do país dele.
- **Duelar.** Ninguém morre: acaba quando um dos dois fica com pouca vida. Vencer rende Coroas e 5 de reputação.
- **Contratar por um dia.** Um de cada vez, por 30 Coroas mais 2 por nível. Peça para seguir, esperar ou atacar. Ninguém aceita se vocês disputam o mesmo alvo ou se você é procurado em 3 reinos.

Um aventureiro vencido passa três dias em uma taverna. Ferir um sem duelo custa reputação no reino dele.

#### A bolsa e a armadura

Cada um tem a própria bolsa, com Coroas, poções e o que achou nas aventuras. Ela enche quando ele termina um trabalho, mesmo longe de você. Em **Vamos negociar?** você compra o que ele tem e vende o que ele procura, até acabarem as Coroas dele. Uma vez por dia ele também propõe uma troca direta de um item por outro.

As armaduras são de verdade: aparecem no corpo e seguram dano. Com dinheiro no bolso, ele compra uma melhor na cidade. Você também pode vender a ele uma peça melhor que a que está usando, e ele a veste na hora.

![Uma armadura para cada aventureiro](imagens/aventureiros-armaduras.jpg)

#### Se você atacar

1. O primeiro golpe pode ter sido sem querer: ele se afasta e avisa. No segundo, luta.
2. Ele não vem só para cima. Cansa, recua e anda em volta para estudar você, ergue o escudo ou desvia, sai da frente de flechas e magias e aproveita quando você come ou está atordoado. Quanto maior o nível, melhor ele faz isso.
3. Ferido, corre para beber uma poção. Um golpe firme nessa hora derruba o frasco.
4. Perdendo, os tímidos e os brincalhões fogem; os sábios e os orgulhosos se rendem; os corajosos e os ranzinzas só se rendem a alguém muito mais forte.
5. Quem se rende espera a sua decisão. **Poupar** devolve 5 de reputação. **Tomar** as Coroas ou um item da bolsa custa 15. Atacar quem se rendeu faz ele lutar até o fim.

Depois da briga ele não negocia nem ajuda você até ouvir um pedido de desculpas, que custa algumas Coroas.

![Magnus lutando de martelo e escudo](imagens/aventureiros-briga.jpg)

### Contratos de caça

Aparecem no balcão da guilda com a marca **CONTRATO**. A sede, no centro da capital, oferece três e fica com os mais difíceis; as outras, um de até rank B.

| Rank | Alvos | Pontos | Coroas |
| --- | --- | --- | --- |
| D | Beto Dedoleve (30), Ragna Cortavento (45) | 60 | 350 |
| C | Nadir Escorpião (62), Mordan (75), Greta Curto-Circuito (90) | 100 | 600 |
| B | Ulf Avalanche (115), Yasmin Miragem (135), Balthus Marionete (155) e seis criaturas raras | 160 | 1.000 |
| A | Kragg Meio-Martelo (185), Khalil Incêndio (215) e os seis bosses | 240 | 1.600 |
| S | Selene, a Viúva Branca (260), Ninguém (295) | 360 | 2.600 |

O número é o nível. Os procurados mudam de esconderijo, e o Atlas mostra onde estão enquanto você tem o contrato. Cada um tem um golpe só dele e tenta fugir uma vez quando está perdendo. Depois de vencido, fica cinco dias preso.

Outro aventureiro pode aceitar o mesmo contrato. O Atlas mostra a distância dele até o alvo, e quem vencer primeiro fica com o prêmio. Se o seu contratado vencer, o prêmio é seu.

### Caçadores de recompensa

Com -100 de reputação ou menos em algum reino, até três caçadores podem vir atrás de você, no máximo uma vez por dia. Uma trompa avisa antes. Eles não entram em cidades, dungeons nem lutas de boss, e soltam Coroas e um item quando caem.

### Postos de fronteira e caravanas

Entre cada dois países vizinhos há um forte, metade de cada um, ligado por estrada às duas capitais. O Atlas mostra os quatro desde o começo.

| Posto | Entre |
| --- | --- |
| Posto da Neve e do Trovão | Nevária e Trovália |
| Posto do Trovão e do Sol | Trovália e Solária |
| Posto do Sol e da Sombra | Solária e Umbrália |
| Posto da Sombra e da Neve | Umbrália e Nevária |

No posto há guardas, um comandante de cada país e três barracas, com mercadorias que mudam todo dia. Cada uma vende até 4 vezes por dia de cada coisa.

Oito caravanas viajam sem parar entre as capitais, mesmo longe de você. O Atlas mostra as que estão a até 1.500 blocos. Fale com o mercador na carroça para comprar da carga ou para:

- **Escoltar:** fique perto até a emboscada e vença os bandidos. Paga 180 Coroas, ou 100 se você só ajudou de passagem, e dá reputação nos dois países. Em guerra, paga o dobro naquela estrada. São pagas até 4 por dia.
- **Assaltar:** vença os três guardas e pegue a carga. Tira 40 de reputação no país dela e 20 no outro.

Quando a carga chega, aqueles itens ficam uns 6% mais baratos no destino. Quando se perde, ficam 10% mais caros, e o país leva de 2 a 3 dias para mandar outra.

### Guerras

A partir do dia 14, a cada 7 dias do jogo há 15% de chance de dois vizinhos brigarem por um posto. Só há uma guerra por vez, e nenhuma cidade é danificada. Um mensageiro corre até você, se estiver ao ar livre, e todos leem o aviso no chat.

- **Você tem um dia para escolher.** Fale com o mensageiro, com um dos comandantes do posto ou com um dos dois governantes. Lutar por um lado tira 15 de reputação no outro. Também dá para ficar de fora.
- **Batalhas:** uma por dia, no pátio do posto, até um lado vencer duas. Lutam 8 soldados de cada lado ao mesmo tempo, e os reservas entram pelos portões. Se você escolheu um lado e não está lá, a batalha espera uns 2 minutos e depois acontece sem você.
- **Missões de guerra** nas guildas dos dois países trazem um soldado a mais e melhoram as chances.
- **Paz:** quem é Lorde de um dos dois pode pedir ao governante uma carta de paz e levá-la ao outro trono. Paga 500 Coroas e 60 de reputação em cada país.

Quem luta do lado vencedor ganha 600 Coroas e 40 de reputação; do lado que perdeu, 200 e 25. Cada soldado inimigo vencido vale mais 15 Coroas, até 30. O vencedor fica com a bandeira do posto e cobra 10% menos por 10 dias; quem perdeu cobra 10% mais e oferece missões de reconstrução.

### Festivais

A cada 10 dias do jogo, um dos seis reinos passa o dia em festa, em rodízio: Nevária, Trovália, Solária, Umbrália, Cindária e Estelária. O primeiro é no dia 10. O chat avisa quando começa, e o Atlas marca o próximo. Um reino em guerra não festeja.

A festa fica na praça central da capital, com barracas, banda, moradores dançando e o **mestre da festa**, que explica o jogo do dia. Os preços daquele reino caem uns 15%, dentro do limite de sempre.

| Reino | Comida da festa (10 minutos) | Jogo | Prêmio |
| --- | --- | --- | --- |
| Nevária | Fondue do Inverno: +15% de resistência | Acertar 8 bonecos com bolas de neve em 45 s | Globo de Neve |
| Trovália | Rosca Relâmpago: +15% de energia | Bater no gongo quando a faísca passar da faixa dourada, 5 vezes em 40 s | Catavento do Trovão |
| Solária | Bolo do Sol: +15% de dano | Atravessar 14 argolas, na ordem, em 45 s | Relógio de Sol |
| Umbrália | Maçã Enfeitiçada: +15% de mana | Apanhar 12 vaga-lumes em 45 s | Pote de Vaga-lumes |
| Cindária | Bolo Vulcão: menos 45% de dano de fogo e lava | Ficar 30 s no círculo, com no máximo 2 brasas tocando em você | Vulcão em Miniatura |
| Estelária | Taça da Galáxia: queda lenta | Repetir a ordem das estrelas por 4 rodadas | Esfera das Estrelas |

Toda comida de festa também cura por 10 segundos. O prêmio é um bloco decorativo, mais 150 Coroas e 10 de reputação, uma vez por festival. Depois disso, dá para jogar de novo por diversão.

### A batalha final

O último desafio do mod é o **Dragão do Vazio**. Nenhum reino o vence sozinho, então primeiro você junta os seis governantes.

1. Fale com o **Rei Orin**, em Estelária, e pergunte sobre a escuridão.
2. Fale com a **Rainha Rubra**, em Cindária.
3. Fale com **Isolda, Bastião, Azir e Morgana**, na ordem que quiser.
4. Volte a Orin.

Cada um só aceita se você for **Amigo** do reino dele (100 de reputação) e se ele não estiver em guerra. Quem ainda não conhece você oferece uma missão ali mesmo. Se houver guerra, enquanto você junta os reis pode pedir a carta de paz mesmo sem ser Lorde. Depois que os seis aceitam, nenhuma guerra nova começa até o dragão cair. O Atlas marca, em roxo, as capitais que faltam.

Quando Orin abre o portal, todos os jogadores a até 24 blocos dele vão juntos. **Prepare-se antes:** é a luta mais difícil do mod, pensada para nível alto, com as melhores armas e armaduras.

O dragão tem 14.000 de vida, segura metade do dano e tem quatro etapas, cada uma com golpes novos. Ele alterna entre voar e pousar. A mordida, a patada e a cauda podem ser aparadas.

| Governante | Como ajuda na arena |
| --- | --- |
| Isolda | Escudos de gelo contra sopros e explosões. Quando ela avisar, corra para um deles: só o escudo salva do maior golpe da última etapa |
| Bastião | Um raio derruba o dragão se ele voar por muito tempo |
| Azir | Queima o dragão no chão, e ele recebe 25% mais dano por 15 s |
| Morgana | Um círculo que cura e limpa efeitos ruins, quando alguém está com pouca vida |
| Rubra | Um chamado que dá +25% de dano por 15 s |
| Orin | Dois portais curtos, para chegar às costas do dragão. Também devolve quem cai da ilha, com 15% da vida a menos |

Lutam ainda 60 soldados, 10 de cada reino, 2 de cada por vez. Eles podem morrer; os reis só se ajoelham por um tempo.

**Se você cair,** não perde itens nem XP. Quando todos caem, a batalha acaba, e dá para tentar de novo no dia seguinte do jogo.

**A primeira vitória** dá o [Crepúsculo do Dragão](#armas-dos-bosses), o título Herói dos Seis Reinos, 5.000 Coroas, 20.000 de XP, 60 de reputação em cada reino e artefatos de rank S. As seguintes, uma por dia, dão 1.500 Coroas, 6.000 de XP, 10 de reputação e artefatos. O Herói também entra em Estelária sem outros títulos, a menos que seja procurado lá.

### Quadro de notícias

Fica na praça central de toda cidade, ao lado da guilda. Mostra o que aconteceu no mundo, os procurados do país e por onde andam, o tempo e os preços que mais mudaram.

## Nevária: animais, monstros e itens

### Animais e monstros

Vivem nos biomas de Nevária, nunca dentro das cidades. Os monstros nascem no escuro e, como os mobs das dungeons, acompanham o seu nível: no 300, recebem um quarto do dano e causam o triplo. Os golpes corpo a corpo podem ser aparados.

| Animal | Vida | Comida que atrai | Solta | Ao apanhar |
| --- | --- | --- | --- | --- |
| Alce | 40 | Trigo, maçã, bagas doces | Bife e couro | Revida, com 7 de dano |
| Pinguim | 10 | Bacalhau, salmão | Penas e bacalhau | Foge |
| Lebre Gigante | 16 | Cenoura, cenoura dourada, dente-de-leão | Coelho, pele e, às vezes, o pé | Foge |
| Boi-almiscarado | 36 | Trigo | Bife, lã marrom e couro | Foge |

| Monstro | Vida | Dano | Como luta |
| --- | --- | --- | --- |
| Lobo de Gelo | 24 | 5 | Morde e salta, em matilhas de 3 a 5 que se defendem juntas |
| Urso das Cavernas | 64 | 8 | Só ataca quem chega a 9 blocos ou bate nele; patadas e investida |
| Troll da Neve | 150 | 12 | Raro. Golpeia o chão e arremessa gelo. Solta esmeraldas, Mithril e, às vezes, Cristal de Mana ou Sangrita |
| Zumbi Congelado | 28 | 4 | Cada golpe congela, e o frio continua ferindo por alguns segundos |
| Aranha de Gelo | 24 | 4 | Morde, salta e cospe gelo que prende por 1,5 s; dá para rolar e aparar mesmo preso |

### Comidas

Todas dão Aconchego, que aumenta a resistência em 5% por nível, até 15%. Comer outra não soma: vale o efeito mais forte.

| Comida | Receita (bancada) | Fome | Aconchego |
| --- | --- | --- | --- |
| Ensopado do Norte | Tigela, cenoura, bagas doces e carne de boi, carneiro ou coelho, crua ou assada | 10 | +15% por 5 min |
| Pão de Mel (2) | Três trigos em linha e um frasco de mel acima do meio | 7 | +5% por 4 min |
| Chá Quente | Garrafa de água e duas bagas doces | 2 | +10% por 3 min; também tira o congelamento |

### Armas e armadura da guarda

Não têm receita: são vendidas nas lojas de armas e de armaduras de Nevária. São mais fortes que as de Mithril e mais fracas que as de Sangrita.

| Arma | Dano | Golpes por segundo | Habilidade | Ao acertar |
| --- | --- | --- | --- | --- |
| Presa de Gelo | 10 | 1,6 | Redemoinho | Deixa o alvo lento por 2 s |
| Alabarda da Geleira | 14,5 | 1,05, com +1,5 bloco de alcance | Fissura | Deixa o alvo lento por 2 s |

A **Armadura da Guarda de Nevária** dá 22 de proteção. As peças valem entre as de Oricalco e as de Sangrita de Guerra. Com 2 peças, 8% de corte de dano. Com 4, também +10% de dano, +60 de energia, 4% de corte, e devolve 20% dos golpes de perto. Qualquer peça protege do congelamento. As armas são consertadas com gelo azul e a armadura, com barras de Mithril.

## Trovália: animais, monstros e itens

### Animais e monstros

Vivem nos biomas de Trovália, nunca dentro das cidades. Valem as mesmas regras de Nevária: os monstros nascem no escuro, acompanham o seu nível e têm os golpes corpo a corpo aparáveis. O carneiro e os cinco monstros não se ferem com raios.

| Animal | Vida | Comida que atrai | Solta | Ao apanhar |
| --- | --- | --- | --- | --- |
| Carneiro Elétrico | 20 | Trigo, grama, dente-de-leão | Carneiro, lã e, às vezes, cobre | Revida, com 5 de dano, e dá choque em quem bate de perto |
| Garça Prateada | 12 | Bacalhau, salmão, peixe tropical | Penas e, às vezes, pepitas de ferro | Foge batendo as asas e plana até o chão |
| Cavalo dos Ventos | 28 | Trigo, açúcar, maçã, fardo de feno | Couro e, às vezes, penas | Foge |
| Lagarto de Cobre | 12 | Olho de aranha, bagas doces ou brilhantes | Cobre bruto | Foge |

O Cavalo dos Ventos é domado como o cavalo comum: monte até ele aceitar e coloque uma sela. É mais rápido que quase todos, salta alto e aguenta quedas maiores. Para procriar, precisa estar domado e comer cenoura ou maçã dourada.

| Monstro | Vida | Dano | Como luta |
| --- | --- | --- | --- |
| Falcão da Tempestade | 26 | 6 | Voa em volta de você, ataca com as garras e mergulha. Atordoado, cai no chão |
| Javali Elétrico | 42 | 7 | Chifrada e uma corrida longa. Se bater em uma parede, fica tonto |
| Golem de Cobre Partido | 160 | 13 | Raro. Soco largo, pancada no chão e um raio reto que sai do peito. Solta cobre, esmeraldas, Mithril e, às vezes, Oricalco ou Sangrita |
| Esqueleto Relampejante | 24 | 5 | Mantém distância e atira flechas de faísca; de perto, bate com o arco. Não queima de dia |
| Creeper da Tempestade | 26 | 9 | Carrega por 1,5 s e explode. Afaste-se 6 blocos ou apare para ele desistir. Quebra menos blocos que o creeper comum |

### Comidas

Todas dão Fôlego, que aumenta a energia máxima em 5% por nível, até 15%. Comer outra não soma: vale o efeito mais forte.

| Comida | Receita (bancada) | Fome | Fôlego |
| --- | --- | --- | --- |
| Torta de Carne | Dois trigos, um ovo e carne de boi, porco, carneiro, galinha ou coelho, crua ou assada | 10 | +15% por 5 min |
| Queijo Prateado (3) | Balde de leite e favo de mel | 6 | +5% por 4 min |
| Suco de Frutas | Garrafa de vidro, maçã, fatia de melancia e bagas doces | 4 | +10% por 3 min |

### Armas e armadura da guarda

Não têm receita: são vendidas nas lojas de armas e de armaduras de Trovália.

| Arma | Dano | Golpes por segundo | Habilidade | Ao acertar |
| --- | --- | --- | --- | --- |
| Agulha da Tempestade | 8,25 | 2,0, com +0,25 bloco de alcance | Corte Relâmpago | 25% de chance de uma faísca saltar para outro inimigo a até 5 blocos, com 40% do dano da arma |
| Lança do Raio | 12 | 1,35, com +1,75 bloco de alcance | Empalar | A mesma faísca |

A **Armadura da Guarda de Trovália** dá 19 de proteção. As peças valem como as de Oricalco de Guerra. Com 2 peças, +12% de velocidade de ataque. Com 4, também +8% de dano, +80 de energia, e habilidades de arma causam +20% de dano. As armas são consertadas com bloco de cobre e a armadura, com barras de Mithril.

## Solária: animais, monstros e itens

Valem as mesmas regras de Nevária: os animais se reproduzem, os monstros nascem no escuro e acompanham o seu nível, e os golpes corpo a corpo podem ser aparados. O fogo dos monstros queima quem apanha, mas não se espalha pelo mundo.

### Animais e monstros

| Animal | Vida | Comida que atrai | Solta | Jeito |
| --- | --- | --- | --- | --- |
| Camelo de Carga | 36 | Cacto, trigo | Bife e couro | Calmo; os cestos são enfeite |
| Antílope | 18 | Trigo, maçã, cenoura | Carneiro e couro | O mais rápido; foge de quem chega perto sem se agachar ou trazer comida |
| Suricato | 8 | Olho de aranha, ovo | Coelho e pele | Anda em grupo e fica em pé vigiando |
| Tucano | 8 | Melancia, maçã, bagas doces | Penas e frango | Voa |

| Monstro | Vida | Dano | Como luta |
| --- | --- | --- | --- |
| Escorpião de Brasa | 30 | 5 | Pinças de perto e um ferrão que queima por 4 s. Não se queima |
| Hiena | 22 | 3,5 | Duas mordidas seguidas, em bandos de 3 a 5. A risada chama e acelera o bando |
| Leão de Fogo | 150 | 12 | Raro. Patadas, bote e um rugido que fere e queima a até 6 blocos. Solta esmeraldas, Oricalco, vara de blaze e, às vezes, Cristal de Mana ou Sangrita |
| Zumbi Mumificado | 30 | 4,5 | Não queima no sol. Cada golpe tira fome, e o abraço tira muito mais |
| Aranha das Dunas | 26 | 4,5 | Espera enterrada na areia. Morde, joga areia que cega por 2,5 s e salta do chão |

### Comidas

Todas dão Tempero, que aumenta o dano corpo a corpo em 5% por nível, até 15%. Comer outra não soma: vale o efeito mais forte.

| Comida | Receita (bancada) | Fome | Tempero |
| --- | --- | --- | --- |
| Espetinho | Graveto, beterraba e carne assada de boi, carneiro, frango, coelho ou porco | 8 | +10% por 4 min |
| Arroz Temperado | Tigela, duas sementes de trigo, cenoura e dente-de-leão | 9 | +15% por 5 min |
| Doce de Tâmara (2) | Uma maçã entre dois açúcares, em linha | 4 | +5% por 4 min; come-se depressa |

### Armas e armadura da guarda

Não têm receita. Também ficam entre as de Mithril e as de Sangrita.

| Arma | Dano | Golpes por segundo | Habilidade | Ao acertar |
| --- | --- | --- | --- | --- |
| Cimitarra Solar | 9,25 | 1,8 | Corte Relâmpago | Queima por 2 s |
| Glaive de Brasa | 14 | 1,1, com +2 blocos de alcance | Colheita | Queima por 2 s |

A **Armadura da Guarda de Solária** dá 21 de proteção. As peças valem como as de Sangrita de Guerra, e cada uma segura 10% do dano de fogo. Com 2 peças, +15% de dano. Com 4, também +5% de dano, +5% de velocidade de andar, incendeia e causa +20% em quem está em chamas. As armas são consertadas com pó de blaze e a armadura, com barras de Mithril.

## Umbrália: animais, monstros e itens

### Animais e monstros de Umbrália

Valem as mesmas regras de Nevária: não nascem nas cidades, os monstros nascem no escuro e acompanham o seu nível, e os golpes corpo a corpo podem ser aparados.

| Animal | Vida | Comida que atrai | Solta | Ao apanhar |
| --- | --- | --- | --- | --- |
| Cervo Violeta | 20 | Bagas doces, bagas luminosas, maçã | Carneiro, couro e, às vezes, ametista | Foge aos saltos |
| Coruja | 10 | Coelho e galinha crus | Penas e, às vezes, galinha | Voa para longe |
| Sapo Luminoso | 12 | Olho de aranha, bola de slime | Bolas de slime, bagas luminosas e, às vezes, tinta brilhante | Foge pulando |
| Caracol Gigante | 30 | Cogumelos | Bolas de slime, cogumelos e, raramente, concha de náutilo | Fecha-se na casca por 5 s, e só um quinto do dano passa |

| Monstro | Vida | Dano | Como luta |
| --- | --- | --- | --- |
| Aranha das Sombras | 26 | 5 | Some em fumaça por meio segundo, reaparece nas suas costas e morde |
| Pantera Noturna | 32 | 6 | Dá a volta para chegar por trás; o bote pelas costas causa 80% a mais |
| Árvore Desperta | 170 | 12 | Rara. Parece uma árvore até alguém chegar a uns 6 blocos. Braçadas, pancada no chão e raízes que saem embaixo de você: quando o chão tremer, saia do lugar, porque nem parry nem roll as seguram |
| Zumbi Fúngico | 30 | 4 | Solta em volta de si uma nuvem de esporos que envenena, por 1 s |
| Bruxa do Charco | 30 | 4 | Fica longe e arremessa três frascos: veneno, lama que deixa lento e névoa que cega e tira 20% da mana |

A Árvore Desperta solta esmeraldas, Cristal de Mana e, às vezes, Mithril ou Sangrita.

### Comidas de Umbrália

Todas dão Lucidez, que aumenta a mana máxima em 5% por nível, até 15%. Comer outra não soma: vale o efeito mais forte. Lucidez e Aconchego podem estar ativos juntos.

| Comida | Receita (bancada) | Fome | Lucidez |
| --- | --- | --- | --- |
| Sopa de Cogumelos | Tigela, cogumelo vermelho, cogumelo marrom e batata | 9 | +15% por 5 min |
| Geleia Roxa (2) | Bola de slime, bagas doces e açúcar | 5 | +5% por 4 min |
| Vinho de Amoras | Frasco de vidro, três bagas doces e açúcar | 2 | +10% por 3 min; não deixa tonto |

### Armas e armadura da guarda de Umbrália

Não têm receita: são vendidas nas lojas de Umbrália. São mais fortes que as de Mithril e mais fracas que as de Sangrita.

| Arma | Dano | Golpes por segundo | Habilidade | Ao acertar |
| --- | --- | --- | --- | --- |
| Foice Umbral (duas mãos) | 13 | 1,15, com +1 bloco de alcance | Colheita | Puxa um pouco o alvo |
| Presa da Noite (uma mão) | 6,5 | 2,6, com 0,25 bloco a menos de alcance | Golpe das Sombras | 50% a mais de dano pelas costas |

A **Armadura da Guarda de Umbrália** dá 18 de proteção. As peças valem como as de Sangrita Arcana. Com 2 peças, +100 de mana. Com 4, também +14% de poder, +30% de regeneração, e magias recarregam 20% mais rápido. As armas são consertadas com blocos de ametista e a armadura, com barras de Mithril.

## Estelária: animais, monstros e itens

### Animais e monstros de Estelária

Vivem nas ilhas de fora do End, a mais de 1.000 blocos do centro. Na ilha do reino não nasce nenhum. Os monstros acompanham o seu nível, e os golpes corpo a corpo podem ser aparados.

| Bicho | Vida | Dano | Como é |
| --- | --- | --- | --- |
| Medusa Flutuante | 14 | - | Pacífica, flutua e brilha. Segue fruta do coro e bagas luminosas, que também servem para reproduzi-la. Solta Néctar e, às vezes, tinta brilhante |
| Caçador do Eclipse | 44 | 8 | Some, aparece de um lado para enganar, some de novo e golpeia pelas suas costas, o que escurece a vista por 3 s. De longe, atira uma lasca de eclipse |
| Baleia Estelar | 260 | 14 | Rara e enorme. Só luta com quem a fere |

**Como vencer a Baleia Estelar sem voar:** ela mergulha em você e fica encalhada no chão por 2,5 s, ao alcance de qualquer espada. Também desce para bater com a cauda, golpe que dá para aparar. Quando ela canta, três estrelas caem onde você estava: saia dos círculos. Ela solta ametista, ossos, esmeraldas, Astralita, Cristal Estelar e, às vezes, Vazionita. Se morrer sobre o vazio, o saque aparece onde está quem a venceu.

O Caçador do Eclipse solta pérolas do End e, às vezes, membrana de phantom ou Astralita bruta.

### Comidas de Estelária

Todas dão Queda Lenta, boa para atravessar de uma ilha a outra.

| Comida | Receita (bancada) | Fome | Queda Lenta |
| --- | --- | --- | --- |
| Fruta Estelar | Fruta do coro, pó de pedra luminosa e açúcar | 4 | 1 min; come-se depressa, mesmo sem fome |
| Néctar | Frasco de vidro, fruta do coro, bagas luminosas e açúcar | 3 | 3 min; bebe-se mesmo sem fome |
| Bolo Lunar (2) | Fruta Estelar em cima de trigo, ovo e trigo | 9 | 5 min |

### Armas e armadura da guarda de Estelária

Não têm receita. As armas ficam perto das de Astralita.

| Arma | Dano | Golpes por segundo | Habilidade | Ao acertar |
| --- | --- | --- | --- | --- |
| Florete Astral (uma mão) | 11 | 2,2, com +0,5 bloco de alcance | Empalar | Você ganha Velocidade por 2 s |
| Foice do Eclipse (duas mãos) | 17 | 1,15, com +1 bloco de alcance | Colheita | Enfraquece o alvo por 3 s |

A **Armadura da Guarda de Estelária** dá 24 de proteção, e as peças valem como as de Infernita de Guerra. Com 2 peças, +12% de velocidade de andar. Com 4, também +8% de velocidade, +80 de energia, 10 blocos a mais de queda sem dano, e roll, parry e habilidades gastam 30% menos energia. O limite de 4x de velocidade continua valendo. As armas são consertadas com fragmentos de ametista.

## Cindária: animais, monstros e itens

### Animais e monstros de Cindária

Vivem nos biomas do Nether, em basalto, pedra negra, netherrack e afins, e nenhum se queima. Os monstros acompanham o seu nível, e os golpes corpo a corpo podem ser aparados.

| Animal | Vida | Comida que atrai | Solta | Ao apanhar |
| --- | --- | --- | --- | --- |
| Tatu de Basalto | 26 | Fungo carmesim, fungo distorcido, fungo do Nether | Costeleta de porco crua e basalto | Enrola-se por 5 s, e só um décimo do dano passa. Também se enrola se você correr perto dele; chegue andando |

| Monstro | Vida | Dano | Como luta |
| --- | --- | --- | --- |
| Morcego de Cinza | 18 | 4,5 | Voa em bando e desce para morder. Quando pairar em cima de você sacudindo as asas, saia de baixo: a cinza cega por 2 s. O bando não solta cinza todo de uma vez |
| Serpente de Lava | 180 | 13 | Rara. Nada na lava, morde e chicoteia quem está na margem, cospe fogo em quem se afasta e salta para terra |

Não é preciso entrar na lava para vencer a Serpente. Fique a alguns passos da margem: ela mergulha a cabeça, salta e passa uns 4 segundos em terra, ao alcance da espada, antes de voltar. O que ela solta não se perde na lava: cai aos seus pés. São esmeraldas, creme de magma, Sangrita e, às vezes, Cristal de Brasa ou Infernita.

### Comidas de Cindária

Todas dão Pele de Cinza, que segura parte do dano de fogo e de lava, até 45%. Comer outra não soma: vale o efeito mais forte. Diferente da poção de Resistência ao Fogo, ela nunca anula o dano.

| Comida | Receita (bancada) | Fome | Dano de fogo e lava |
| --- | --- | --- | --- |
| Pão de Carvão (2) | Um carvão vegetal entre dois trigos, em linha | 6 | -15% por 4 min |
| Carne na Brasa | Carne crua de boi, porco ou carneiro e pó de blaze | 9 | -30% por 4 min |
| Pimenta Recheada | Fungo carmesim, batata assada e cogumelo marrom | 8 | -45% por 5 min |

### Armas e armadura da guarda de Cindária

Não têm receita: são vendidas nas lojas de Cindária. São mais fortes que as de Sangrita e um pouco mais fracas que as de Infernita, e não queimam se caírem na lava.

| Arma | Dano | Golpes por segundo | Habilidade | Ao acertar |
| --- | --- | --- | --- | --- |
| Malho da Forja (duas mãos) | 19,5 | 0,8, com +0,25 bloco de alcance | Terremoto | Queima por 3 s; se o alvo já queimava, as brasas acendem os monstros em volta |
| Lâmina de Cinza (uma mão) | 9,75 | 1,7 | Redemoinho | Queima por 3 s; 20% a mais de dano em quem está em chamas |

A **Armadura da Guarda de Cindária** dá 24 de proteção, e as peças ficam entre as de Sangrita e as de Infernita de Guerra. Com 2 peças, corta 10% do dano recebido. Com 4, também +15% de dano, mais 5% de corte e, com menos de 40% da vida, recebe 30% menos dano. As armas são consertadas com creme de magma e a armadura, com barras de Infernita.

## Configuração

| O que mudar | Onde | Valores |
| --- | --- | --- |
| Tremor da câmera | `config/minesla-client.toml`, em `tremorDaCamera` | 0 desliga, 1 é o normal, até 2 |
| Braços nos golpes em primeira pessoa | `config/minesla-client.toml`, em `golpesEmPrimeiraPessoa` | `true` ou `false` |
| Corações em uma fileira só | `config/minesla-client.toml`, em `coracoesEmUmaFileira` | `true` ou `false` |
| Vida em números, a sua e a dos mobs e bosses | `config/minesla-client.toml`, em `vidaDosMobs` | `true` ou `false` |
| Vida dos amigos do grupo na tela | `config/minesla-client.toml`, em `vidaDoGrupo` | `true` ou `false` |
| Números de dano e o total no canto | `config/minesla-client.toml`, em `numerosDeDano` | `true` ou `false` |
| Quantidade de XP | `config/minesla-server.toml`, em `multiplicadorDeXp` | 0 desliga, 1 é o normal, até 100 |
| Dano entre jogadores e contra aventureiros | `config/minesla-server.toml`, em `danoEmDuelos` | 0,5 é o normal (metade); 1 é o dano inteiro, até 5 |
| Quebra de blocos | `/gamerule mineslaSkillsBreakBlocks false` | `true` ou `false`; também aparece ao criar o mundo |
| Moradores ativos perto de você | `config/minesla-server.toml`, em `moradoresPorPerto` | O normal é 28; menos alivia o computador |
| Chance de guerra a cada 7 dias | `config/minesla-server.toml`, em `chanceDeGuerra` | O normal é 15 (%); 0 desliga as guerras |
| Proteção das cidades | `config/minesla-server.toml`, em `protegerCidades` | `true` ou `false` |

A pasta `config` fica dentro de `.minecraft`. Em um servidor, ela fica na pasta do servidor. O arquivo `minesla-server.toml` aparece depois que você abre um mundo pela primeira vez.

### Comandos de administrador

Precisam de permissão de operador ou de um mundo com comandos liberados.

| Comando | Efeito |
| --- | --- |
| `/minesla xp <jogadores> <valor>` | Dá XP |
| `/minesla pontos <jogadores> <valor>` | Dá pontos extras |
| `/minesla nivel <jogadores> <valor>` | Define o nível, de 1 a 300 |
| `/minesla coroas <jogadores> <valor>` | Dá Coroas |
| `/minesla guilda <jogadores> <valor>` | Dá pontos de guilda |
| `/minesla rank <jogadores> <0 a 6>` | Dá um rank, de F (0) a S (6) |
| `/minesla artefatos <jogadores> <0 a 6>` | Dá os artefatos do baú de uma dungeon de missão, de F (0) a S (6) |
| `/minesla livros <jogadores>` | Dá os 30 livros de encantamento do mod, no nível máximo |
| `/minesla cidade <0 a 25>` | Leva você à estação de uma cidade: 0 a 5 em Nevária, 6 a 11 em Trovália, 12 a 17 em Solária, 18 a 23 em Umbrália, 24 em Cindária e 25 em Estelária |
| `/minesla recriar <cindaria ou estelaria> confirmar` | Na próxima vez que o mundo abrir, guarda uma cópia do Nether ou do End inteiro e o cria de novo, com o reino. Tudo o que você construiu lá fica só na cópia |
| `/minesla reputacao <reino> <jogadores> <valor>` | Soma ou tira reputação |
| `/minesla aventureiro <nome>` | Traz um aventureiro para perto, por exemplo `otto` |
| `/minesla procurado <nome>` | Traz um procurado para perto, por exemplo `incendio` |
| `/minesla cacadores` | Manda caçadores de recompensa atrás de você |
| `/minesla dungeon <nome>` | Dá a missão de uma dungeon e a faz surgir ao lado, por exemplo `rusted_mine` |
| `/minesla posto <0 a 3>` | Leva você a um posto de fronteira |
| `/minesla caravana <0 a 7>` | Leva você até uma caravana |
| `/minesla caravana emboscada` | Faz bandidos atacarem a caravana mais próxima |
| `/minesla guerra comecar <0 a 3>` | Começa uma guerra por aquele posto |
| `/minesla guerra batalha` | Faz a próxima batalha começar agora |
| `/minesla guerra parar` | Acaba com a guerra, sem vencedor |
| `/minesla festival <reino>` | Marca o festival daquele reino para hoje e leva você até lá |
| `/minesla batalha unir` | Faz os seis governantes aceitarem |
| `/minesla batalha trono` | Leva você até o trono de Orin |
| `/minesla batalha arena` | Começa a batalha final na hora, só com você |
| `/minesla batalha etapa <1 a 4>` | Pula para uma etapa da luta |
| `/minesla batalha vencer` | Derruba o dragão |
| `/minesla batalha parar` | Acaba com a batalha e traz todos de volta |
| `/minesla pesca <peixe, tesouro ou boss>` | Escolhe a sua próxima fisgada e, com a linha na água, faz morder na hora. Peixes pelo id, como `crystal_pike` |
| `/minesla montaria <espécie> <1 a 30>` | Dá uma montaria já domada, por exemplo `dune_raptor 1`. As outras são `snow_wolf`, `storm_griffin`, `moon_stag`, `magma_salamander` e `void_ray` |
| `/minesla montaria selvagem` | Faz aparecer por perto a montaria do reino em que você está |
| `/minesla redefinir <jogadores>` | Volta ao início: nível 1, sem pontos |

Use `@s` para você mesmo, por exemplo `/minesla nivel @s 50`. Se o nível novo não cobrir os pontos já gastos, todos são devolvidos. No criativo, os itens ficam em sete abas: materiais, armas, armaduras, cajados, artefatos, ferramentas e mochilas, e criaturas (ovos dos bosses e mobs).

## Solução de problemas

| Problema | O que fazer |
| --- | --- |
| O jogo não abre ou reclama de versão | Confira se é o Minecraft 1.21.1 com NeoForge 21.1.200 ou mais novo, e se há só um `.jar` do Minesla em `mods` |
| O mod não aparece no jogo | Confira se o perfil escolhido no launcher é o do NeoForge |
| Não acho minérios nem dungeons | Vá a regiões que ninguém explorou ou crie um mundo novo |
| Uma tecla não funciona | Em Opções > Controles, procure teclas em vermelho: elas estão repetidas |
| O parry não sai | Segure uma arma na mão principal; cajados comuns não aparam golpes |
| A habilidade não sai | Veja se há energia e se a recarga acabou, no ícone ao lado da barra de itens |
| O botão direito não ataca com a segunda arma | As duas armas precisam ser de uma mão |
| A magia não sai | Veja se há mana e se a recarga acabou |
| A câmera treme demais | Diminua `tremorDaCamera` na configuração |
| O lugar da missão está vazio | No modo Pacífico ninguém aparece. Mude a dificuldade |
| A loja está sem ninguém | Ela abre só de dia |
| Ninguém me atende e os guardas atacam | Você é procurado. Fale com o emissário, do lado de fora do portão da capital |
| O aventureiro do Atlas não está lá | Ele continua andando. O Atlas se atualiza sozinho; siga a marca |
| A sala da dungeon não abre | Vença todos os inimigos das duas ondas. Depois de 15 s sem ferir ninguém, os que faltam brilham |
| A sala do boss não abre | Vença o boss. Se todos morrerem, ela reabre em 3 s |
| O jogo fecha ao aparar um golpe de boss | Era um erro da versão 0.4.0. Troque o mod pela versão 0.4.1 ou mais nova |
| O jogo fechou sozinho | Guarde o arquivo mais novo da pasta `.minecraft/crash-reports` e o `.minecraft/logs/latest.log`, e conte o que você estava fazendo |
