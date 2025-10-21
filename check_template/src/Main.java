//TIP コードを<b>実行</b>するには、<shortcut actionId="Run"/> を押すか
// ガターの <icon src="AllIcons.Actions.Execute"/> アイコンをクリックします。
import com.fazecast.jSerialComm.SerialPort;

public class Main {
    public static void main(String[] args) {
        SerialPort port = SerialPort.getCommPort("COM5"); // 必要に応じて変更
        port.setComPortParameters(57600, 8, SerialPort.ONE_STOP_BIT, SerialPort.NO_PARITY);
        port.setComPortTimeouts(SerialPort.TIMEOUT_READ_BLOCKING, 1000, 0);

        if (!port.openPort()) {
            System.out.println("❌ ポートを開けませんでした。");
            return;
        }

        System.out.println("✅ COM5を開きました。登録済みテンプレートを確認中...");

        for (int page = 0; page < 4; page++) { // 各ページ = 64テンプレート x 4 = 256
            byte[] cmd = buildTemplateIndexCommand(page);
            port.writeBytes(cmd, cmd.length);

            byte[] response = new byte[44]; // Header(9) + Data(32) + Checksum(2) + 1余裕
            int bytesRead = port.readBytes(response, response.length);

            if (bytesRead < 44 || response[9] != 0x00) {
                System.out.println("❌ ページ " + page + " の取得に失敗しました（ステータス: " +
                        (bytesRead >= 10 ? String.format("%02X", response[9]) : "N/A") + "）");
                continue;
            }

            System.out.println("📄 ページ " + page + " の登録テンプレート:");
            for (int i = 0; i < 32; i++) {
                int b = response[10 + i] & 0xFF;
                for (int bit = 0; bit < 8; bit++) {
                    if ((b & (1 << (7 - bit))) != 0) {
                        int index = page * 64 + i * 8 + bit;
                        System.out.println("✅ インデックス " + index + " にテンプレートがあります");
                    }
                }
            }
        }

        port.closePort();
        System.out.println("🔚 完了しました。");
    }

    private static byte[] buildTemplateIndexCommand(int page) {
        // TemplateIndex command (0x1F)
        byte[] body = {
                0x01,       // Packet identifier (command)
                0x00, 0x04, // Length = 4 bytes
                0x1F,       // Instruction: TemplateIndex
                (byte) page // Page number (0~3)
        };

        // チェックサム計算
        int checksum = 0;
        for (byte b : body) {
            checksum += b & 0xFF;
        }

        // 完成したパケットを構築
        return new byte[] {
                (byte) 0xEF, 0x01,                       // Header
                (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, // Address
                body[0], body[1], body[2], body[3], body[4],
                (byte) ((checksum >> 8) & 0xFF),         // Checksum high
                (byte) (checksum & 0xFF)                 // Checksum low
        };
    }
}