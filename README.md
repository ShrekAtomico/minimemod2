# Chaos Blocks - Mod Forge 1.20.1

Toda vez que você quebra um bloco, **TODOS** os blocos daquele tipo nos chunks carregados viram outro bloco totalmente aleatório!

## Como compilar

### Pré-requisitos
- Java 17+
- Git

### Build
```bash
# Clone/download os arquivos
cd chaos-blocks

# Compila o mod (gera o .jar em build/libs/)
./gradlew build
```

### Instalação
1. Coloque o `.jar` gerado em `build/libs/chaos-blocks-1.0.0.jar` na pasta `mods` do seu perfil Forge 1.20.1
2. Inicie o jogo

## Configuração

O mod cria um arquivo de config em `config/chaosblocks-common.toml`:

```toml
[general]
# Máximo de substituições por quebra (0 = ilimitado, CUIDADO!)
maxReplacementsPerBreak = 50000

# Se true = TODOS chunks carregados. Se false = só chunk do jogador
globalLoadedChunks = true

# Cooldown em ticks entre eventos (20 ticks = 1 seg)
cooldownTicks = 0

[blacklists]
# Blocos que NUNCA serão escolhidos como substituição
replacementBlacklist = [
    "minecraft:bedrock",
    "minecraft:end_portal",
    "minecraft:command_block",
    "minecraft:lava",
    "minecraft:water",
    # ... mais blocos perigosos
]

# Blocos que NÃO ativam o caos quando quebrados
triggerBlacklist = [
    "minecraft:air",
    "minecraft:bedrock"
]

[debug]
debugLogging = false
```

## Como funciona

1. Você quebra qualquer bloco (ex: pedra)
2. O mod escolhe um bloco aleatório de TODOS os blocos registrados no jogo (ex: diamante, TNT, grama, etc.)
3. **Todos** os blocos de pedra em **todos os chunks carregados** viram o bloco aleatório
4. O caos se espalha!

## Exemplos de caos

| Quebrou... | Virou... | Resultado |
|------------|----------|-----------|
| Pedra | TNT | Mundo explode quando você anda |
| Terra | Diamante | Rico instantâneo (até quebrar diamante) |
| Madeira | Lava | Floresta vira inferno |
| Areia | Bedrock | Mapas de sobrevivência quebrados |
| Vidro | Portal do End | Janelas teleportam |

## ⚠️ Avisos

- **Pode causar lag** se houver muitos blocos para substituir (limite padrão: 50k)
- **Salve seu mundo antes de testar** - o caos é irreversível!
- Em servidores, afeta todos os jogadores online
- Blocos com TileEntity (baús, fornos, etc.) são ignorados na substituição para evitar crashes

## Personalização

Edite `config/chaosblocks-common.toml` para:
- Adicionar/remover blocos das blacklists
- Mudar o limite de substituições
- Ativar modo local (só chunk do jogador)
- Adicionar cooldown entre eventos

## Licença

MIT - Faça o que quiser, mas não me culpe pelo seu mundo destruído!