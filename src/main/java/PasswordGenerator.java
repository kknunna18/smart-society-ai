import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PasswordGenerator {

    public static void main(String[] args) {

        BCryptPasswordEncoder encoder =
                new BCryptPasswordEncoder();

        System.out.println(encoder.encode("Admin@123"));
        System.out.println(encoder.encode("Manager@123"));
        System.out.println(encoder.encode("Resident@123"));
    }
}