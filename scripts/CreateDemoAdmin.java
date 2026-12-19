import java.util.Arrays;
import smart.Passwords;

class CreateDemoAdmin {
    public static void main(String[] args) {
        var console = System.console();
        if (console == null) throw new IllegalStateException("Use an interactive terminal.");
        char[] password = console.readPassword("New demo admin password (8-64 characters): ");
        if (password == null) return;
        try {
            String hash = Passwords.hash(new String(password));
            System.out.println("USE smart_attendance;");
            System.out.println("INSERT IGNORE INTO sys_department(name) VALUES ('Demo');");
            System.out.printf("INSERT INTO sys_user(account,pwd,name,dept,rid,since_day) SELECT 'demo_admin','%s','Demo Administrator',id,1,CURRENT_DATE() FROM sys_department WHERE name='Demo';%n", hash);
        } finally {
            Arrays.fill(password, (char) 0);
        }
    }
}
