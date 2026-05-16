import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.ArrayList;

public class ClientUDP {

    public static void main(String[] args) throws IOException {
            //collect ip and port args
            InetAddress ip = InetAddress.getByName(args[0]);
            int port = Integer.parseInt(args[1]);
            DatagramSocket clientSock = new DatagramSocket();
            BufferedReader clientInput = new BufferedReader(new InputStreamReader(System.in));


            //client does not connect to server until after command is parsed, so that quit will bypass connecting and exit immediately
            while(true) {
                String command = clientInput.readLine();
                String[] comArgs = command.split(" ");

                if (comArgs[0].charAt(0) == 'q'){ //quit
                    break;
                }

                // send command to server
                byte[] clientData = command.getBytes();
                clientSock.send(new DatagramPacket(clientData, clientData.length, ip, port));
                DatagramPacket response = new DatagramPacket(new byte[100], 100);
                String responseMsg;
                switch(comArgs[0].charAt(0)){
                    case 'p':
                        //checks file length and tells server
                        File file = new File(comArgs[1]);
                        String lenStr = "LEN:"+file.length();
                        clientData = lenStr.getBytes();
                        clientSock.send(new DatagramPacket(clientData, clientData.length, ip, port));

                        //upload file to server
                        put(comArgs[1], clientSock, port, ip);

                        //catch FIN from server and output feedback
                        clientSock.receive(response);
                        responseMsg = new String(response.getData(),0, response.getLength(), StandardCharsets.UTF_8);
                        if(responseMsg.contains("FIN")){
                            System.out.println("File successfully uploaded.");
                        } else {
                            System.out.println("Error in uploading file");

                        }
                        break;
                    case 'g':
                        //catch file length from server
                        clientSock.receive(response);
                        responseMsg = new String(response.getData(), StandardCharsets.UTF_8);
                        int length = Integer.parseInt(responseMsg.substring(4).trim());

                        //download file from server
                        get(comArgs[1], clientSock, length, port, ip);

                        //get server feedback (success/fail)
                        clientSock.receive(response);
                        responseMsg = new String(response.getData(), StandardCharsets.UTF_8);
                        System.out.println(responseMsg);
                        break;
                    default:
                        break;
                }


            }
            clientInput.close();
        }
        //send ack message
        public static void ack(DatagramSocket sock, int port, InetAddress ip) throws IOException {
            byte[] ackStr = "ACK".getBytes();
            sock.send(new DatagramPacket(ackStr, ackStr.length, ip, port));
        }
        //break given file into packets of size packetSize(bytes), returned as an arraylist of byte arrays
        public static ArrayList<byte[]> packetize(int packetSize, FileInputStream fis, long lengthLeft) throws IOException {
            ArrayList<byte[]> returnList = new ArrayList<byte[]>();
            while (lengthLeft > 0) {
                if (lengthLeft >= packetSize) {
                    byte[] chunk = new byte[packetSize];
                    fis.read(chunk, 0, packetSize);
                    returnList.add(chunk);
                    lengthLeft -= packetSize;
                } else {
                    int left = (int)lengthLeft;
                    byte[] chunk = new byte[left];
                    fis.read(chunk, 0, left);
                    returnList.add(chunk);
                    lengthLeft = 0;
                }
            }
            return returnList;
        }

        public static void put(String filepath, DatagramSocket sock, int port, InetAddress ip) throws IOException {
            File file = new File(filepath);
            FileInputStream sendingFile = new FileInputStream(file);
            ArrayList<byte[]> chunks = packetize(1000, sendingFile, file.length());
            int counter = 0;
            String responseMsg;
            for(byte[] chunk: chunks){
                do {
                    sock.send(new DatagramPacket(chunk, chunk.length, ip, port));
                    // System.out.println("pkt "+ counter+ " sent");
                    DatagramPacket response = new DatagramPacket(new byte[50], 50);
                    sock.receive(response);
                    responseMsg = new String(response.getData(), StandardCharsets.UTF_8);
                    if (responseMsg.contains("ACK")) {
                        //System.out.println("ack " + counter + " received");
                    }
                    counter++;
                }while(!responseMsg.contains("ACK")); //resend packet if no ACK received;
            }

            sendingFile.close();


        }
        public static void get(String filepath, DatagramSocket sock, int length, int port, InetAddress ip) throws IOException {
            String filename = Paths.get(filepath).getFileName().toString();

            File newFile = new File(filename);
            FileOutputStream receivedFile = new FileOutputStream(newFile);
            int totalBytesRead = 0;

            while (totalBytesRead < length) {
                byte[] buffer = new byte[1000];
                DatagramPacket pkt = new DatagramPacket(buffer, 1000);
                sock.receive(pkt);
                receivedFile.write(pkt.getData(), 0, pkt.getData().length);
                totalBytesRead += pkt.getData().length;
                ack(sock, port, ip);
            }
            byte[] finStr = "FIN".getBytes();
            sock.send(new DatagramPacket(finStr, finStr.length, ip, port));
            receivedFile.close();
        }



}
