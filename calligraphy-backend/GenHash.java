import org.mindrot.jbcrypt.BCrypt;
public class GenHash {
    public static void main(String[] args) {
        String hash1 = BCrypt.hashpw("123456", BCrypt.gensalt());
        System.out.println("new hash: " + hash1);
        System.out.println("verify: " + BCrypt.checkpw("123456", hash1));
    }
}
