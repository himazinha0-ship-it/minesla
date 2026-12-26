# Andamento das fases 7 a 9

Nota curta para quem continuar o trabalho. O plano completo está no documento do projeto, aprovado pelo Ever em 25/12/2026.

- **Fase 7, Nevária (0.7.0):** pronta para testar. Falta o Ever jogar. Não conferido: som, multiplayer de verdade, Windows, FPS em uma placa de vídeo.
- **Fase 8, Trovália, Solária e Umbrália (0.8.0):** pronta para testar. Pede um mundo novo. Não conferido: som, multiplayer de verdade, Windows, FPS em
  uma placa de vídeo, equilíbrio dos bichos, preços e testes de rank B.
- **Fase 9, reputação e aventureiros (0.9.0):** pronta para testar, em um mundo novo. Não conferido: som, multiplayer de verdade, Windows, FPS em uma placa
  de vídeo, equilíbrio das lutas com procurados de rank A e S, a caçada lendária jogada do começo ao fim.
- **Limpeza e animações (0.9.1):** prontas para testar. Achar as cidades ao abrir o mundo caiu de cerca de 3 s para 0,3 s na nuvem, com o mesmo resultado
  em 6 sementes. Quase não havia código morto, e o jar já estava perto do mínimo. As animações de combate têm sequência por arma, seguem a mira e deixam as
  pernas andando. Não conferido: como elas parecem em movimento a 60 quadros por segundo, só em imagens tick a tick.
- **Acessórios 3D (0.9.2, pedido do Ever em 26/12/2026):** 20 aventureiros, 12 procurados e 3 caçadores com peças próprias, no corpo do jogador.
- **Aventureiros vivos e títulos (0.9.3, pedido do Ever em 26/12/2026):** bolsa, trocas, armaduras, luta com cabeça, rendição; rank e títulos multiplicam
  por cima dos +500%; vida dos mobs em números e corações em uma fileira. Não conferido: som, multiplayer de verdade, Windows e o equilíbrio dos bosses
  contra quem tem rank S. As dungeons de missão por rank estão sendo feitas no branch `claude/project-thread-us466g`.
- **Artefatos e crítico (pedido do Ever em 26/12/2026, branch `claude/artefatos-e-critico`):** 50 artefatos, menu no `K`, crítico por chance. Falta ligar às dungeons de missão
  (uma linha em `QuestDungeons.roll`) e medir o equilíbrio junto com `claude/rebalanceamento`. Não conferido: multiplayer de verdade, som e Windows.
- **Dois títulos em uso (pedido do Ever em 26/12/2026):** até 2 ao mesmo tempo, somados; Senhor das Dungeons com +45%; nenhum título dá Defesa. Sai na próxima versão,
  junto com o rebalanceamento (`claude/rebalanceamento`), as dungeons de missão (`claude/project-thread-us466g`) e os artefatos (`claude/artefatos-e-critico`).
  Os artefatos vêm só dos baús das dungeons de missão, então só dão para ligar com os dois branches juntos (em `QuestDungeons.roll`); os bosses não os soltam.
- **Fase 10 (Nether e End):** aprovada; começa quando essa versão sair. As fases 11 e 12 não foram aprovadas.
