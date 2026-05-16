import java.io.*;
import java.net.*;


public class ClientTCP {
    public static void main(String[] args) throws IOException {
        //collect ip and port args
        InetAddress ip = InetAddress.getByName(args[0]);
        int port = Integer.parseInt(args[1]);

        BufferedReader clientInput = new BufferedReader(new InputStreamReader(System.in));


        //client does not connect to server until after command is parsed, so that quit will bypass connecting and exit immediately
        while(true) {
            String command = clientInput.readLine();
            String[] comArgs = command.split(" ");

            if (comArgs[0].charAt(0) == 'q'){ //quit
                break;
            }

            Socket sock = new Socket(ip, port);

            BufferedReader fromServer = new BufferedReader(
                    new InputStreamReader(sock.getInputStream()));
            PrintWriter toServer = new PrintWriter(
                    new OutputStreamWriter(sock.getOutputStream()), true);
            OutputStream sockOut = sock.getOutputStream();
            InputStream sockIn = sock.getInputStream();

            toServer.println(command); // send command to server

            switch(comArgs[0].charAt(0)){
                case 'p':
                    //checks file length and tells server
                    File file = new File(comArgs[1]);
                    toServer.println(file.length());
                    put(comArgs[1], sockOut);
                    break;
                case 'g':
                    String len = fromServer.readLine(); //reads file length from server
                    int length = Integer.parseInt(len);
                    get(comArgs[1], sockIn, length);
                    break;
                default:
                    break;
            }
            String serverFeedback = fromServer.readLine();
            System.out.println(serverFeedback);

            fromServer.close();
            toServer.close();
            sock.close();
        }
        clientInput.close();
    }
    public static void put(String filepath, OutputStream sockOut) throws IOException {
        //reads file into byte array, then writes that byte array to the socket
        File file = new File(filepath);
        FileInputStream sendingFile = new FileInputStream(file);
        byte[] fileBytes = new byte[(int)file.length()];
        int bytesRead = sendingFile.read(fileBytes);
        sockOut.write(fileBytes, 0, bytesRead);
        sockOut.flush();
        sendingFile.close();


    }
    public static void get(String filepath, InputStream in, int length) throws IOException {
        //reads entire file into byte array from socket, writes to file
        FileOutputStream receivedFile = new FileOutputStream(filepath);
        byte[] fileBytes = new byte[length];
        int bytesRead = in.read(fileBytes, 0, length);
        receivedFile.write(fileBytes, 0, bytesRead);


        receivedFile.close();
    }

}
