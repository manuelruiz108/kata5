package kata5;

public class Main {
    public static void main(String[] args) throws Exception {
        if (args.length < 5) {
            System.err.println("Uso: java -jar fibonacci-service.jar <id> <host> <port> <consulUrl> <serviceName>");
            System.exit(1);
        }
        Webservice webservice = new Webservice(
                args[0],
                args[1],
                Integer.parseInt(args[2]),
                args[3],
                args[4]
        );
        webservice.start();
    }
}