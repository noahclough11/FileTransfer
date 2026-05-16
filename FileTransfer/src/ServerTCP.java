import java.io.*;
import java.net.*;
import java.nio.file.Paths;

public class ServerTCP {
    public static void main(String[] args) throws IOException {

        //start up server on given port
        int port = Integer.parseInt(args[0]);
        ServerSocket serverSock = new ServerSocket(port, 50, InetAddress.getByName("127.0.0.1"));
        System.out.println("Server running on port " + port +", "+ serverSock.getInetAddress());

        while(true) {
            Socket sock = serverSock.accept();
            //save client ip for creating directories
            String clientIP = sock.getInetAddress().getHostAddress();

            //create reader and writer to send/receive messages with client
            BufferedReader fromClient = new BufferedReader(
                    new InputStreamReader(sock.getInputStream()));
            PrintWriter toClient = new PrintWriter(
                    new OutputStreamWriter(sock.getOutputStream()), true);
            OutputStream sockOut = sock.getOutputStream();
            InputStream sockIn = sock.getInputStream();
            String command = fromClient.readLine();
            String[] comArgs = command.split(" ");
            //'get', 'put', and 'quit' are the only commands implemented, so only first letter needs to be checked
            switch(comArgs[0].charAt(0)){
                case 'p':
                    String len = fromClient.readLine(); //reads file length from client
                    int length = Integer.parseInt(len);
                    put(comArgs[1], clientIP, sockIn, length);
                    toClient.println("File successfully uploaded");
                    toClient.flush();
                    break;
                case 'g':
                    //appends client directory to file path
                    File file = new File(clientIP, comArgs[1]);
                    toClient.println(file.length()); //send file length to client
                    get(file, clientIP, sockOut);
                    toClient.println("File delivered from server");
                    toClient.flush();
                    break;
                case 'q':
                    break;
                default:
                    toClient.println("Invalid command. Please use get <filepath> or put <filepath>, or \'quit\' to exit.");
            }
            fromClient.close();
            toClient.close();
            sock.close();


        }
    }

    public static void put(String filepath, String clientAddress, InputStream in, int length) throws IOException {
        String filename = Paths.get(filepath).getFileName().toString();

        //makes file with client's ip if it doesn't exist already
        File clientIPdir = new File(clientAddress);
        clientIPdir.mkdirs();

        File newPath = new File(clientAddress, filename);
        FileOutputStream receivedFile = new FileOutputStream(newPath);
        byte[] fileBytes = new byte[length];
        //reads entire file into byte array from socket, writes to file
        int bytesRead = in.read(fileBytes, 0, fileBytes.length);
        receivedFile.write(fileBytes, 0, bytesRead);


        receivedFile.close();


    }
    public static void get(File file, String clientAddress, OutputStream sockOut) throws IOException {
        FileInputStream sendingFile = new FileInputStream(file);
        //reads file into byte array, then writes that byte array to the socket
        byte[] fileBytes = new byte[(int)file.length()];
        int bytesRead = sendingFile.read(fileBytes);
        sockOut.write(fileBytes, 0, bytesRead);
        sockOut.flush();
        sendingFile.close();
    }
}
