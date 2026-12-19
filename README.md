# Wake on LAN (App para Android em JAVA)

Aplicativo Android, simples e moderno para ligar computadores remotamente pela rede local através do protocolo **Wake-on-LAN (WoL)** com **Magic Packets**.

Construído **em Java** com **Material Components**, **RecyclerView** e **Executors/Threads**.

---

##  Funcionalidades

- **Cadastro de Dispositivos**:
  - Nome (ex: *Meu PC*).
  - Endereço MAC (com formatação automática e validação de 12 dígitos hexadecimais).
  - IP de Broadcast ou IP de destino (padrão: `255.255.255.255`).
  - Porta UDP (padrão: `9`).
- **Persistência Local**:
  - Salva a lista de dispositivos no armazenamento local via `SharedPreferences` (JSON).
- **Disparo com 1 Toque**:
  - Botão **LIGAR DISPOSITIVO** com ícone de energia.
  - Envio em segundo plano via `DatagramSocket` (UDP) sem travar a interface.
  - Envia 3 pacotes a cada 50ms para garantir recepção em redes Wi-Fi.
  - Feedback visual via `Snackbar` e animação de progresso.
- **Gerenciamento**:
  - Menu no card para **Editar** ou **Excluir** dispositivos, com **Desfazer** ao excluir.
  - Botão **LIGAR TODOS** para acordar todos os dispositivos de uma vez.
  - Card mostra quando foi o **último sinal** enviado para cada dispositivo.
  - Validação de MAC (formatos `AA:BB:...`, `AA-BB-...`, `AABB.CCDD.EEFF` e sem separador), IP/hostname e porta, com bloqueio de MAC duplicado.

---

## ⬇️ Download

Baixe a versão mais recente na página de [Releases](https://github.com/massudesu/WakeOnLan/releases/latest).

### Novidades da v1.2.0

- Um dispositivo por tela: deslize para o lado para ver o card de cada dispositivo, com indicador de posição
- Correção: os cards voltam a aparecer na tela inicial

### Novidades da v1.1.0

- Botão **LIGAR TODOS**
- Último sinal enviado exibido no card
- Desfazer ao excluir um dispositivo
- Validação mais rígida de MAC, IP/hostname e porta, sem MAC duplicado
- Android 15 (targetSdk 35)

---

##  Como funciona o Magic Packet?

O protocolo Wake-on-LAN envia um pacote UDP especial na porta 9 (ou 7):
1. **Cabeçalho**: 6 bytes consecutivos com valor `0xFF` (`FF:FF:FF:FF:FF:FF`).
2. **Carga útil**: 16 repetições consecutivas do endereço MAC da placa de rede (16 * 6 = 96 bytes).
3. **Tamanho Total**: 102 bytes.

---

## 📂 Estrutura do Projeto em Java

- [`MainActivity.java`](app/src/main/java/com/wakeonlan/app/MainActivity.java) — Activity principal gerenciando a lista e os diálogos.
- [`Device.java`](app/src/main/java/com/wakeonlan/app/model/Device.java) — Modelo do dispositivo e serialização JSON.
- [`WolSender.java`](app/src/main/java/com/wakeonlan/app/network/WolSender.java) — Montagem dos 102 bytes e envio UDP Broadcast em segundo plano.
- [`DeviceRepository.java`](app/src/main/java/com/wakeonlan/app/repository/DeviceRepository.java) — Persistência local com SharedPreferences.
- [`DeviceAdapter.java`](app/src/main/java/com/wakeonlan/app/adapter/DeviceAdapter.java) — Adaptador do RecyclerView para exibição dos cards.
- [`activity_main.xml`](app/src/main/res/layout/activity_main.xml) — Layout principal com Toolbar, RecyclerView e Empty State.
- [`item_device.xml`](app/src/main/res/layout/item_device.xml) — Layout de cada card de dispositivo.
- [`dialog_add_edit_device.xml`](app/src/main/res/layout/dialog_add_edit_device.xml) — Diálogo de cadastro/edição.

---

# Configuração do Wake on LAN (WoL) no Windows

## Passo 1: Ativar na BIOS/UEFI

Você precisa garantir que a placa-mãe mantenha a placa de rede energizada quando o PC estiver desligado.

1. Reinicie o computador e pressione repetidamente a tecla de acesso à BIOS (geralmente **F2**, **F12**, **Delete** ou **F10**).
2. Procure por abas como **Advanced**, **Power Management** ou **Config**.
3. Ative opções com nomes semelhantes a:
   - `Wake on LAN`
   - `Power On By PCI-E`
   - `Resume by PME`
   - `ErP Ready`: esta opção deve estar **desativada (`Disabled`)**, pois ela corta a energia das portas quando o PC desliga.
4. Salve as alterações e saia pressionando **F10**.

---

## Passo 2: Configurar no Windows (Placa de Rede e Magic Packet)

Agora você deve configurar o sistema operacional para permitir que o pacote de rede ligue a máquina.

### 1. Ativar o Magic Packet

1. Clique com o botão direito no menu Iniciar e selecione **Gerenciador de Dispositivos**.
2. Expanda a categoria **Adaptadores de rede**.
3. Clique com o botão direito na sua placa de rede (geralmente *Intel*, *Realtek* ou *Killer Ethernet*) e escolha **Propriedades**.
4. Vá até a aba **Avançado**.
5. Na lista de propriedades, procure por **Wake on Magic Packet** (ou *Ativar por Pacote Magic*) e mude o valor para **Enabled (Ativado)**.

### 2. Permitir o despertar do sistema

1. Na mesma janela de propriedades, mude para a aba **Gerenciamento de Energia**.
2. Marque a opção `Permitir que este dispositivo acorde o computador`.
3. Marque também a subopção `Permitir apenas que um Pacote Magic acorde o computador`. Isso evita que o PC ligue sozinho por qualquer tráfego de rede comum.

---

## Passo 3: Desativar a Inicialização Rápida

O recurso de Inicialização Rápida do Windows 10/11 coloca o PC em um estado híbrido que pode impedir o funcionamento do Wake on LAN (WoL).

1. Abra o **Painel de Controle** e vá em **Opções de Energia**.
2. No menu esquerdo, clique em **Escolher a função dos botões de energia**.
3. Clique em **Alterar configurações não disponíveis no momento**, no topo da tela.
4. Desmarque a caixa **Ligar inicialização rápida**.
5. Clique em **Salvar alterações**.

---
