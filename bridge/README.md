# Soberania Bridge

Mod próprio do modpack *Soberania: Ferro e Mana* (NeoForge 21.1.264, Minecraft 1.21.1, Java 21).
Licença GPL-3.0-only. Decisão de arquitetura: ADR-007 ("cidadão com alma Tensura").

## O que faz

### Vassalos (Tensura ↔ MineColonies)
- **Juramento de vassalagem**: o Selo de Vassalagem (`soberania:selo_de_vassalagem`, item registrado pelo KubeJS do pack)
  usado num súdito nomeado do jogador, dentro da colônia dele com Taverna construída, transforma o súdito num visitante da Taverna
  com nome, gênero, aptidões convertidas (classe por EP, raça e skills) e vida/dano extras. Qualquer raça jura; raças sem tabela
  usam multiplicadores neutros.
- **Aparência do próprio monstro**: no cliente, o cidadão-vassalo é desenhado por um "boneco" do mob original, criado a partir
  do NBT guardado no juramento, com pose, rotação, animação de andar e equipamento do cidadão.
- **Alma Tensura** (M2): EP, magículas, aura e todas as skills (com maestria) do monstro passam para o cidadão; as passivas valem
  no corpo dele, e o que ele ganhar como cidadão é lido de volta para o registro (sobrevive à recriação da entidade).
- **Quem não jura**: tipos de criatura na tag `soberania:nao_jura_vassalagem` (dragões do Ice and Fire, pelo datapack do pack)
  são recusados pelo Selo. O juramento tira a criatura do mundo, e uma montaria viraria morador da Taverna.
- **Ficha**: usar o Selo num cidadão-vassalo mostra nome, raça, classe, EP e skills no chat (o Selo não é gasto).
- **Trégua**: guardas não atacam súditos do Tensura cujo dono é membro (não hostil) da colônia
  (mixin em `AbstractEntityAIGuard.isAttackableTarget`).
- O vínculo cidadão ↔ vassalo fica no NBT do `CitizenData` (mixin) e sobrevive à contratação.

### Capital, moradores e missões
- **Capital** (`capital/`): em mundo novo, procura terreno plano e seco perto do ponto inicial, cola a cidade de
  `resources/capital/capital.schem` (gerada por `tools/capital`), nivela a borda e põe os moradores nos marcadores. O jogador nasce na praça.
  Desligar: `capital.erguer_em_mundos_novos` em `config/soberania_bridge-common.toml`.
- **Proteção**: os chunks da cidade são de um time de servidor do FTB Chunks chamado "Capital", sem briga entre jogadores, sem explosão e sem dano de criatura.
- **Comando** (nível 2, menos `onde`): `/soberania capital onde|recolar|proteger|fundar`.
- **Moradores** (`npc/`): entidade `soberania:npc`, invulnerável, com fala, loja, missões e contratos descritos em `data/<ns>/npcs/*.json`.
- **Missões** (`mission/`): correntes em `data/<ns>/missions/*.json` com objetivos `kill`, `deliver`, `advancement` e `visit`. Mortes contam para
  quem está a até 32 blocos. O progresso é por jogador e fica no mundo.
- **Destinos** (`destination/`): busca de estruturas em fatias de 12 ms por tick, para não travar o servidor, com mapa marcado e ponto no Xaero.
- **Guilda** (`compat/GuildCompat`): o quadro do Tensura: Guild abre pelos nossos moradores; os contratos são os de `data/soberania/guild_tasks`.

### Passagem para o Império (`capital/passage/`)
- `/soberania imperio` (ou `/soberania imperio teleporte`), para todo jogador, de qualquer mundo: um círculo se abre, conta 10 segundos, desfaz o corpo
  nos 2 últimos e o refaz no meio da praça. Config: `imperio.teleporte` e `imperio.segundos`.
- **O que quebra**: dano que tirou vida, coração dourado ou vida espiritual, inclusive o que o Tensura tira por fora do dano do jogo (`PassageRules.isHurt`);
  morrer; mudar de mundo. Golpe que a armadura ou uma habilidade anulou não conta, nem perder vida máxima ao trocar de armadura. Andar pode.
- Quem monta desce, e a montaria fica. Outro mod pode impedir pelo `EntityTeleportEvent.TeleportCommand`.
- **No cliente** (`client/PassageScenes`): os círculos saem de `arte/gerar_circulo.py`; o corpo usa o mesmo corte da barreira (`DissolvingBuffers`),
  que ao refazer guarda o que está embaixo da linha em vez do que está em cima. Em primeira pessoa, um véu roxo cobre a tela na hora da passagem.

### Barreira do reino (`capital/barrier/`)
- Quatro paredes em volta da planta da capital, do fundo do mundo ao céu, 8 blocos para fora da muralha. Só existe no mundo principal e com a capital
  de pé; cidade antiga usa o próprio tamanho. Config em `soberania_bridge-common.toml`: `barreira.ligada`, `barreira.folga`, `barreira.efeitos`.
- **Quem encosta e é maligno é vaporizado**: trava, brilha em roxo, desfaz-se dos pés para cima em roxo e dourado e some em 2 segundos. É retirado do
  mundo, não morto: sem saque, XP, EP nem crédito, sem slime se dividindo nem segunda fase de chefe. Disparo de maligno que venha de fora apaga na
  parede, pelo caminho inteiro que fez no tick e antes de acertar alguém atrás dela, mesmo que o dono já tenha sumido; e dano de maligno lá fora não alcança quem está dentro. Sem ninguém a 72 blocos, ou com 24 se desfazendo, a criatura some sem espetáculo.
- **Quem é maligno** (`MalignRule`, com o que `BarrierJudge` lê de cada mod): tudo que o jogo marca como inimigo; categoria de monstro que não seja
  neutra; e a tag `soberania_bridge:barreira_vaporiza`. Neutra ou bicho só quando chega atacando gente. Quase tudo do Tensura é "monstro" neutro,
  por isso goblin e lagarto em paz passam e os da lista `tensura:hostile_monster` não.
- **Quem nunca é**: jogador, morador, colono, guarda e a tag `soberania_bridge:barreira_ignora`; e o que tem jogador no fim da linha de donos
  (`Masters`: domado, nomeado, súdito, invocado, sombra do Domador), mesmo com o dono fora do jogo, ou está com um jogador montado.
- **Nascimento**: hostil não nasce dentro, nem por gerador. O que alguém põe de propósito (ovo, comando) aparece e é vaporizado meio segundo depois,
  tempo para uma invocação receber dono.
- **Invasão do MineColonies**: o invasor vaporizado conta como abatido, senão a invasão o traria de volta para o mesmo lugar.
- **Custo**: nada varre o mundo. A criatura entra na vigia ao nascer ou mudar de seção perto da parede (24 blocos), e só as vigiadas têm a posição
  comparada a cada tick; dono e alvo só são consultados quando ela entra. Há uma única passada geral, quando a barreira sobe ou muda de lugar.
- **Comando** (nível 2, também pelo console): `/soberania barreira estado`; `testar <tipo>` leva a criatura até a parede e conta o que houve,
  `testar <tipo> dentro` a põe do lado de dentro e `testar <tipo> meu` a dá para você antes; `flecha`, `flecha rapida` (3 blocos por tick),
  `flecha orfa` (o esqueleto some antes) e `disparo <tipo>` (projétil de qualquer mod) atiram de fora numa vaca logo atrás da parede; `julgar <quem>` explica o veredito.

### Nações, emissários e moedas
- **Simulação** (`nations/core/`): Java puro, um passo por dia do jogo, sem criatura nem chunk. `tools/nacoes/simular.sh` roda centenas de mundos
  fora do jogo para conferir o equilíbrio. Fica salva em `data/soberania_nacoes.dat`.
- **Povos e acontecimentos**: `data/<ns>/cultures/*.json` e `data/<ns>/world_events/*.json`.
- **Colônias** entram como nações, com números lidos do MineColonies. Só as que têm gente por perto recebem visita, proposta ou ataque.
- **Ataques** usam o próprio sistema de invasão do MineColonies (`setRaidNextNight`), que decide onde e se dá para chegar.
- **Moeda**: um item só, `soberania:moeda_de_nacao`, com a nação guardada no componente `soberania:moeda_de`.
- **Comando**: `/soberania mundo` abre a tela; `/soberania mundo passar <dias>` (nível 2) adianta o tempo das nações.
- Desligar: `nacoes.ligadas` e `nacoes.noticias_no_chat` em `config/soberania_bridge-common.toml`.
- **Terra de colônia** (`compat/ColonyLand`): quem não pode construir numa colônia também não pode reivindicar os chunks dela no FTB Chunks.

### Roda do dharma (Adaptabilidade)
- Quem tem a habilidade única Adaptabilidade (Tensura: More Skills) carrega uma roda de oito raios sobre a cabeça, mais apagada se a habilidade
  estiver desligada. A cada adaptação ela gira um raio e brilha; a imunidade ao corte espiritual dá um giro maior, com clarão. O giro é visto a até 48 blocos.
- Não há sincronização própria de quem tem a roda: o ManasCore já manda as habilidades de um jogador a todos que o veem.
- `compat/AdaptabilityWatch` só lê os números que a habilidade guarda no jogador, e só é ligado se o mod existir. As texturas são de `arte/gerar_roda.py`.
- Teste: `/soberania roda` e `/soberania roda forte` (nível 2) mostram o giro sem mexer na habilidade.
- **Golpes:** 4 giros até anular o golpe de uma criatura. De chefe e de jogador são 8, e a adaptação completa tira 75% (`adaptabilidade.giros_contra_chefe` e `adaptabilidade.reducao_contra_chefe`). A habilidade original ainda tira por conta própria até 14% (25% dominada), então do golpe de 100 de um chefe sobram uns 21. As Resistências do Tensura são outra camada: zeram golpe menor que metade da vida atual (`config/tensura/ability/skill/resistance_config.toml`). O que foi aprendido por inteiro numa versão antiga continua inteiro. `adaptability/Foes` diz quem é chefe: tag `c:bosses`, a lista do Tensura, ou barra de chefe com pelo menos 4 mil de EP ou 100 de vida (o Mowzie's Mobs põe barra em tudo).
- **Absorver:** 10%, 40% ou 75% dos atributos, conforme a criatura seja comum, forte ou chefe (`parte_*`, `forte_a_partir_de_*`). O total fica inteiro no jogador; o corpo só usa até o teto do EP próprio (`teto_por_evolucao`, `teto_de_energia`). `atributos_quebrados` nunca contam, nem os que já tinham sido absorvidos.
- Teste: `/soberania adaptabilidade medir` (servidor vazio) mede todas as criaturas; `/soberania adaptabilidade <jogador> prova` confere as regras num jogador de verdade.

### Domador das Sombras (habilidade única)
- Habilidade única de verdade do Tensura, `soberania:domador_das_sombras`, no sorteio de habilidades iniciais (`config/tensura/reincarnation_config.toml`).
- **Coleção:** toda criatura morta pelo portador entra na Legião das Sombras, de qualquer mod, com aparência, atributos, EP e habilidades. Fica de fora quem está na tag `soberania_bridge:sombra_recusada`, clones e invocados do Tensura. Da mesma criatura fica a mais forte. Cada jogador tem um arquivo próprio nos dados do mundo.
- **Espaços:** 5, 7 com a habilidade dominada, 10 com o despertar. Um chefe por vez.
- **Teclas:** Alt troca entre invocar todas, invocar a escolhida e recolher. Agachado, a tecla abre a tela.
- **Em campo:** segue o dono e só luta com quem ele fere, ou com quem fere ele ou as sombras, na hora e por 30 s desde o último golpe. Se foi uma criatura de alguém, quem a mandou também conta. Não quebra blocos, não deixa itens, XP nem EP, não é domada nem vira vassalo. Volta para a sombra quando o dono sai, morre ou troca de dimensão.
- **Amigos:** nenhuma sombra fere, mira, empurra ou envenena o portador, as outras sombras, o time e os aliados do FTB Teams, o grupo da guilda, os moradores de colônias amigas, nem animais, súditos e sombras de qualquer um deles. Um golpe sem querer entre amigos não vira briga. `ShadowTies` diz de quem é cada coisa, inclusive flechas, explosões e o que a sombra faz sem assinar.
- **Defesa do grupo:** quem fere um jogador do mesmo time do FTB ou do mesmo grupo da guilda, a até 32 blocos do portador (`sombras.defende_o_grupo_ate`; 0 desliga), também vira inimigo. O que fere o portador vem sempre antes: `FoeBook` guarda por qual amigo cada um foi marcado, e o esquece se esse amigo sair do grupo. Ficam de fora o time só aliado, o alvo que só o amigo ataca e tudo o que acontece entre amigos.
- **Guilda:** o "[Free Guild]" do nome é do Tensura: Guild e é uma guilda só, a mesma para todos que se registram; por isso não conta como aliança. Conta o grupo criado dentro dela.
- **Na tela** (`client/LegionPanel`): peça única colada na borda direita, no meio da altura. Abre quando algo acontece e se recolhe depois de 7 s. Desce só o que precisar para não cobrir minimapa, efeitos e placar, e encosta na ficha de análise do Tensura enquanto ela está aberta. A textura sai de `arte/gerar_lateral.py`; `gradlew runLegionPanelPreview` desenha tudo sem abrir o jogo.
- **Escudo:** metade do dano do portador é dividida entre as sombras dos espaços. A que morre assim fica presa por uma hora ou mais, junto com o espaço; a que cai em combate volta em 60 a 600 s. O tempo só corre com o portador no jogo.
- **As contas** ficam em `ShadowRules`, sem nada do Minecraft, e `gradlew check` as confere.
- **Sons:** quatro (`sombra.surgir`, `sombra.surgir_todas`, `sombra.voltar` e `sombra.morta`), próprios, montados por `arte/montar_sons_da_sombra.py` a partir de gravações CC0 do OpenGameArt. A origem está em `sounds/sombra/ORIGEM.md`, que vai no jar.
- **Para testar** (permissão 2, serve no console): `/soberania sombras <jogador> dar | tirar | estado | colecao | colecionar <tipo> | espaco <n> <tipo ou vazio> | escolher <n> | invocar [n] | recolher [n] | zerar | dano <valor> | matar <n> | maestria <valor> | abrir | prova | relacao <quem> | aliado <quem> | paz`. `prova` testa sozinho as regras de combate, com duas sombras em campo; `relacao` explica de quem é uma criatura; `aliado` finge que ela é de alguém do grupo.

### Golpe entre gente do mesmo grupo
- `GroupPeace`: jogador do mesmo time do FTB ou do mesmo grupo da guilda não fere o outro com golpe direto, com qualquer arma ou de mão vazia. O ataque para antes de começar, então não há empurrão, fogo, encantamento nem adaptação gasta; `PlayerSweepMixin` tira o amigo da varredura da espada. Time só aliado continua levando.
- Não entram flecha, magia, habilidade nem os bichos do amigo. Interruptor: `grupo.golpe_direto_nao_fere`.

### Armaduras dos metais do reino (`tiers/`, `client/armor3d/`)
- **Indestrutíveis:** nenhuma das 12 peças gasta; no chão, resistem a fogo, lava, cacto e explosão.
- **Poderes pelo conjunto inteiro** (`RoyalSet`), conferidos no servidor. Conjunto misturado vale o metal mais fraco. Cada nível soma os do anterior (`ArmorPower`), e cada poder tem a sua chave em `metais.armadura.poderes`; os números ficam em `metais.armadura`.
- **Um medidor, um estado especial** (`SurgeMeter`): Caldeira na Stiflerita, Ressonância na Velarita, Coroação no Soberânio. O de cima inclui os de baixo. A carga e as esperas ficam gravadas com o jogador (`PowerState`) e sobrevivem à morte e ao reinício.
- **Quem os poderes ferem:** `Sides`, a régua das armaduras e das ferramentas. Na dúvida, ninguém. Chefe (`metais.vida_de_chefe` ou a tag `c:bosses`) sofre o dano, mas não é arremessado nem se ajoelha.
- **Magia** (`MagicLink`): Tensura, Ars Nouveau e Iron's Spells. O Iron's confere a mana inteira antes de lançar e só então cobra a metade.
- **Modelo:** `tools/metais3d/armaduras.py` escreve malha, textura e ícones. No jogo, `RoyalArmorModel` copia a pose que o jogo deu ao corpo e `ArmorMotion` mexe as peças; o brilho é uma segunda passada, com luz cheia. Com mochila ou élitro nas costas, as peças de trás somem. `metais.animacoes` desliga o movimento, `metais.medidor` esconde o medidor.
- **Teclas:** só o passo de cristal, Shift+V, e só existe para quem está com o conjunto que o tem.

### Vários jogadores
- **Loja** (`npc/SoberaniaNpc`): cada cliente ganha um balcão próprio, sem fila.
- **Guerra combinada** (`nations/KingdomWars`): `/soberania guerra desafiar|aceitar|recusar`. A derrota cancela a morte, então não depende de mod de túmulo.
  Apostas e placar ficam salvos; quem estiver fora recebe ao voltar. Um lado sem ninguém por 3 minutos encerra a guerra pelo placar.
- **Em casa**, dano de jogador de fora é cancelado se os reinos não estiverem em guerra.

## Compilar
Os jars dos mods não vão para o git. Antes do primeiro build, copie para `libs/` (da pasta `mods` de uma instalação do pack):
MineColonies, Structurize, BlockUI, Domum Ornamentum, Tensura, Tensura: Guild, SmartBrainLib, GeckoLib, Architectury, FTB Chunks,
FTB Teams, FTB Library, FTB Quests, Xaero's Minimap, Astral Sorcery, Ars Nouveau, Iron's Spells 'n Spellbooks e os jars de dentro de
`META-INF/jars/` do ManasCore (`unzip -j manascore-neoforge-*.jar 'META-INF/jars/*.jar' -d libs`).

```bash
sh gradlew build      # gera build/libs/soberania_bridge-<versão>.jar
```

## Testar
- **Servidor**: copie o jar para um servidor de teste do pack e use uma sonda KubeJS que chame
  `VassalOath.swear(player, alvo, selo)` com um FakePlayer (modelo em `tools/sonda_vassalagem.js` do pack).
- **Cliente**: `run/mods` com os mods acima + KubeJS e Rhino, o script de startup do pack em `run/kubejs/startup_scripts`,
  e um mundo plano montado por script de cena (colônia com **Prefeitura**, sem ela o MineColonies não faz visitantes aparecerem).
  `./gradlew runServer` monta a cena; depois `./gradlew runClient` com `--quickPlaySingleplayer <mundo>`.
