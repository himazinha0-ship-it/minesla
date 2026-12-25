# Minesla Leve

Mod de otimização para Minecraft Java 1.21.1, NeoForge 21.1 e Java 21. Mod id `minesla_leve`, pacote `dev.minesla.leve`.
É a fase 6 do projeto, separada do Minesla RPG: projeto Gradle próprio, `.jar` próprio, e nenhum depende do outro.
O nome é provisório. Textos para o jogador e documentação são em português do Brasil, com tradução em inglês.

## Comandos (dentro desta pasta)

- `./gradlew build`: compila. O jar sai em `build/libs/`.
- `./gradlew runMedir`: abre o jogo, monta cenas de semente fixa, mede com as melhorias desligadas e ligadas e fecha.
  Sem monitor, use `xvfb-run -a -s '-screen 0 1280x720x24'` na frente. As linhas `[medida]`, `[conta]` e `[memoria]` trazem o resultado.
  - `-Proteiro=quadros` (padrão), `perfis`, `folhas`, `memoria`, `telas` (fotos das telas) ou `conferir` (compara a imagem com e sem o mod).
  - `-PsemDesenho` tira o desenho por software da conta, e sobra só o custo do processador. Exige `earlyWindowControl = false` em
    `config/fml.toml` da pasta do jogo.
  - `-PsemMod` roda sem o mod; `-PsemMemoria` desliga só a economia de memória; `-Pjfr=arquivo.jfr` grava um perfil do Java.
  - `-Ppasta=runs/outra` usa outra pasta de jogo. Outros mods (RPG, Sodium) entram na pasta `mods` dela.
  - `options.txt` da pasta precisa de `maxFps:260` e `enableVsync:false`. Não meça duas coisas ao mesmo tempo.

## Decisões

- **Só fica o que faz diferença medida.** Mobs distantes pensando menos foi testado com 300 mobs (10,0 para 9,9 ms por tick) e removido.
- **Somar ao Sodium, não substituir.** O terreno é trabalho dele. Os mixins precisam aplicar com e sem ele. Shaders ficam de fora.
- **Código próprio.** Nada copiado do OptiFine nem de mods cuja licença não permita.
- **`Visao`** traça linhas da câmera até uma grade de pontos na caixa do alvo e, na dúvida, desenha. A malha de 0,5 bloco e a folga de
  0,5 bloco vieram do roteiro `conferir`: com 1 bloco, um mob visto de lado por uma porta sumia. Mudou algo ali, rode `conferir`.
- Bosses, jogadores, projéteis, mobs com nome visível, brilhando, presos ou montados nunca são pulados.
- **`VizinhosCompactos`** troca a tabela que cada estado de bloco guarda por uma conta. Fica desligado se o FerriteCore estiver instalado.
- **Folhas:** só nos gráficos rápidos, em que são opacas; por isso a imagem não muda. O mixin fica em `BlockStateBase`, porque o Sodium
  já acrescenta um `skipRendering` em `LeavesBlock`.
- **Perfis** mudam opções de vídeo do próprio jogo, e só quando o jogador clica.
- `Ajustes` guarda uma cópia das opções em campos estáticos, porque são lidas a cada quadro.
- `src/medidas` é um mod separado que não entra no jar.
