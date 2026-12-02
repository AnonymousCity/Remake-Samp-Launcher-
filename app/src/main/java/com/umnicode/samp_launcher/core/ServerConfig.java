package com.umnicode.samp_launcher.core;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.umnicode.samp_launcher.core.SAMP.Enums.ServerStatus;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.nio.charset.Charset;
import java.util.Arrays;

public class ServerConfig {
    public String IP = "";
    public int Port = 0;

    public String Name = "";
    public String Password = "";

    public String Version = "";
    public String WebURL = "";

    public String Time = "";

    public int OnlinePlayers = 0;
    public int MaxPlayers = 0;

    public String Mode = "";
    public String Map = "";

    public String Language = "";

    public ServerStatus Status = ServerStatus.NONE;

    private static final int DEFAULT_PORT = 7777;
    private static final int MIN_QUERY_TIMEOUT = 2000; // ms
    private static final int RULES_TIMEOUT = 1500; // ms
    private static final Charset QUERY_CHARSET = Charset.forName("ISO-8859-1");

    public ServerConfig(){

    }
    public ServerConfig(ServerStatus Status){
        this.Status = Status;
    }

    static public boolean IsIPCorrect(String IP){
        if (IP.isEmpty()) return false;

        try{
            String[] Parts = IP.split("\\.");
            if (Parts.length != 4) return false;

            for (String str : Parts){
                int i = Integer.parseInt(str);
                if (i < 0 || i > 255) return false;
            }

            return true;
        } catch (NumberFormatException nfe) {
            return false;
        }
    }

    // Query SA-MP server langsung lewat UDP (tanpa API pihak ketiga)
    static public void Resolve(final String IP, int Port, final int PingTimeout, Context context, final ServerResolveCallback Callback){
        final Handler MainHandler = new Handler(Looper.getMainLooper());

        if (!IsIPCorrect(IP)) {
            MainHandler.post(() -> Callback.OnFinish(new ServerConfig(ServerStatus.INCORRECT_IP)));
            return;
        }

        // Port kosong (0) dianggap port default SA-MP
        final int QueryPort = (Port > 0 && Port <= 65535) ? Port : DEFAULT_PORT;

        new Thread(() -> {
            final ServerConfig Config = new ServerConfig();
            Config.IP = IP;
            Config.Port = QueryPort;

            try {
                byte[] Info = SendQuery(IP, QueryPort, 'i', Math.max(PingTimeout, MIN_QUERY_TIMEOUT));

                if (Info == null) {
                    // Tidak ada balasan = server offline / tidak terjangkau
                    Config.Status = ServerStatus.OFFLINE;
                } else {
                    ParseInfo(Info, Config);

                    // Info tambahan (map, versi, web, waktu) - boleh gagal
                    byte[] Rules = SendQuery(IP, QueryPort, 'r', RULES_TIMEOUT);
                    if (Rules != null) ParseRules(Rules, Config);

                    Config.Status = ServerStatus.ONLINE;
                }
            } catch (Exception ex) {
                Log.e("ServerConfig", "Query failed - " + ex.getMessage());
                Config.Status = ServerStatus.FAILED_TO_FETCH;
            }

            MainHandler.post(() -> {
                Callback.OnFinish(Config);
                Callback.OnPingFinish(Config);
            });
        }).start();
    }

    // --- Protokol query SA-MP ---
    private static byte[] BuildQueryPacket(String IP, int Port, char Opcode){
        String[] Parts = IP.split("\\.");

        byte[] Packet = new byte[11];
        Packet[0] = 'S';
        Packet[1] = 'A';
        Packet[2] = 'M';
        Packet[3] = 'P';

        for (int i = 0; i < 4; i++){
            Packet[4 + i] = (byte) Integer.parseInt(Parts[i]);
        }

        Packet[8] = (byte) (Port & 0xFF);
        Packet[9] = (byte) ((Port >> 8) & 0xFF);
        Packet[10] = (byte) Opcode;

        return Packet;
    }

    // Mengembalikan null kalau tidak ada balasan sampai timeout
    private static byte[] SendQuery(String IP, int Port, char Opcode, int Timeout) throws IOException {
        byte[] Request = BuildQueryPacket(IP, Port, Opcode);
        DatagramSocket Socket = new DatagramSocket();

        try {
            Socket.setSoTimeout(Timeout);
            Socket.send(new DatagramPacket(Request, Request.length, InetAddress.getByName(IP), Port));

            byte[] Buffer = new byte[4096];
            DatagramPacket Response = new DatagramPacket(Buffer, Buffer.length);
            Socket.receive(Response);

            int Length = Response.getLength();
            if (Length < 11 || Buffer[10] != (byte) Opcode) return null;

            return Arrays.copyOf(Buffer, Length);
        } catch (SocketTimeoutException ex) {
            return null;
        } finally {
            Socket.close();
        }
    }

    private static void ParseInfo(byte[] Data, ServerConfig Config){
        if (Data.length < 16) return; // header 11 + password 1 + pemain 2 + maks pemain 2

        int[] Pos = { 11 };
        boolean Passworded = Data[Pos[0]++] != 0;

        Config.OnlinePlayers = ReadUInt16(Data, Pos);
        Config.MaxPlayers = ReadUInt16(Data, Pos);

        Config.Name = ReadString32(Data, Pos);
        Config.Mode = ReadString32(Data, Pos);
        Config.Language = ReadString32(Data, Pos);

        Config.Password = Passworded ? "Yes" : "";
    }

    private static void ParseRules(byte[] Data, ServerConfig Config){
        if (Data.length < 13) return;

        int[] Pos = { 11 };
        int Count = ReadUInt16(Data, Pos);

        for (int i = 0; i < Count; i++){
            String Name = ReadString8(Data, Pos);
            String Value = ReadString8(Data, Pos);
            if (Name == null || Value == null) break;

            if (Name.equals("mapname")) Config.Map = Value;
            else if (Name.equals("version")) Config.Version = Value;
            else if (Name.equals("weburl")) Config.WebURL = Value;
            else if (Name.equals("worldtime")) Config.Time = Value;
        }
    }

    private static int ReadUInt16(byte[] Data, int[] Pos){
        if (Pos[0] + 2 > Data.length) return 0;

        int Value = (Data[Pos[0]] & 0xFF) | ((Data[Pos[0] + 1] & 0xFF) << 8);
        Pos[0] += 2;
        return Value;
    }

    // String dengan panjang 4 byte di depan
    private static String ReadString32(byte[] Data, int[] Pos){
        if (Pos[0] + 4 > Data.length) return "";

        int Len = (Data[Pos[0]] & 0xFF) | ((Data[Pos[0] + 1] & 0xFF) << 8) |
                  ((Data[Pos[0] + 2] & 0xFF) << 16) | ((Data[Pos[0] + 3] & 0xFF) << 24);
        Pos[0] += 4;

        if (Len < 0 || Pos[0] + Len > Data.length) return "";

        String Str = new String(Data, Pos[0], Len, QUERY_CHARSET);
        Pos[0] += Len;
        return Str;
    }

    // String dengan panjang 1 byte di depan (null kalau data habis)
    private static String ReadString8(byte[] Data, int[] Pos){
        if (Pos[0] + 1 > Data.length) return null;

        int Len = Data[Pos[0]] & 0xFF;
        Pos[0] += 1;

        if (Pos[0] + Len > Data.length) return null;

        String Str = new String(Data, Pos[0], Len, QUERY_CHARSET);
        Pos[0] += Len;
        return Str;
    }

    static public boolean IsStatusError(ServerStatus Status){
        return (Status != ServerStatus.ONLINE && Status != ServerStatus.OFFLINE && Status != ServerStatus.PENDING);
    }
    static public boolean IsStatusNone(ServerStatus Status){
        return Status == ServerStatus.PENDING;
    }
    static public boolean IsStatusOk(ServerStatus Status){
        return Status == ServerStatus.ONLINE;
    }
}