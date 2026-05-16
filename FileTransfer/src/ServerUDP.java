import javax.xml.crypto.Data;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.ArrayList;

public class ServerUDP {

        public static void main(String[] args) throws IOException {

            //start up server on given port
            int port = Integer.parseInt(args[0]);
            DatagramSocket serverSock = new DatagramSocket(port, InetAddress.getByName("127.0.0.1" )); //can be changed to bind to different host
            System.out.println("Server running on port " + port +", "+ serverSock.getLocalAddress());

            //create packet to receive data from socket into


            while(true) {
                DatagramPacket udpPack = new DatagramPacket(new byte[100], 100);
                serverSock.receive(udpPack);

                //save return ip and port
                InetAddress clientIP = udpPack.getAddress();
                int clientPort = udpPack.getPort();

                //get command from client and parse to string
                String command = new String(udpPack.getData(), StandardCharsets.UTF_8);
                String[] comArgs = command.split(" ");

                //'get', 'put', and 'quit' are the only commands implemented, so only first letter needs to be checked
                switch(comArgs[0].charAt(0)){
                    case 'p':

                        //catch length from client
                        DatagramPacket response = new DatagramPacket(new byte[50], 50);
                        serverSock.receive(response);
                        String responseMsg = new String(response.getData(), 0, response.getLength(), StandardCharsets.UTF_8);
                        int length = Integer.parseInt(responseMsg.substring(4));
                        //download file from client
                        put(comArgs[1].trim(), serverSock, length, clientPort, clientIP);

                        break;
                    case 'g':
                        //checks file length and tells client
                        File file = new File(clientIP.toString().substring(1).trim(), comArgs[1].trim());
                        String lenStr = "LEN:"+file.length();
                        byte[] lenData = lenStr.getBytes();
                        serverSock.send(new DatagramPacket(lenData, lenData.length, clientIP, clientPort));

                        //upload file to client
                        get(file, serverSock, clientPort, clientIP);

                        //catch FIN from client
                        DatagramPacket feedback = new DatagramPacket(new byte[50], 50);
                        serverSock.receive(feedback);
                        String feedbackMsg = new String(feedback.getData(),0, feedback.getLength(), StandardCharsets.UTF_8);
                        if(feedbackMsg.contains("FIN")){
                            serverSock.send(new DatagramPacket("File delivered from server.".getBytes(), "File delivered from server.".getBytes().length, clientIP, clientPort));
                        } else {
                            serverSock.send(new DatagramPacket("Error in file sending".getBytes(), "Error in file sending".getBytes().length, clientIP, clientPort));

                        }
                        break;
                    case 'q':
                        break;
                    default:
                        break;
                }


            }
        }
        public static void ack(DatagramSocket sock, int port, InetAddress ip) throws IOException {
            byte[] ackStr = "ACK".getBytes();
            sock.send(new DatagramPacket(ackStr, ackStr.length, ip, port));
        }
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
        public static void put(String filepath, DatagramSocket sock, int length, int port, InetAddress ip) throws IOException {
            String filename = Paths.get(filepath).getFileName().toString();
            File clientIPdir = new File(""+ip.toString().substring(1));
            clientIPdir.mkdir();
            File newFile = new File(clientIPdir, filename);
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
        public static void get(File file, DatagramSocket sock, int port, InetAddress ip) throws IOException {
            FileInputStream sendingFile = new FileInputStream(file);
            ArrayList<byte[]> chunks = packetize(1000, sendingFile, file.length());
            int counter = 0;
            for(byte[] chunk: chunks){
                sock.send(new DatagramPacket(chunk, chunk.length, ip, port));
                //System.out.println("pkt "+ counter+ " sent");
                DatagramPacket response = new DatagramPacket(new byte[50], 50);
                sock.receive(response);
                String responseMsg = new String(response.getData(), StandardCharsets.UTF_8);
                if(responseMsg.contains("ACK")){
                    //System.out.println("ack "+ counter+ " received");
                }
                counter++;
            }

            sendingFile.close();
        }


}
