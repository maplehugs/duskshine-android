package com.limelight;

import android.content.Context;
import android.os.Build;
import android.provider.Settings;

import com.limelight.computers.ComputerManagerService;
import com.limelight.nvstream.http.ComputerDetails;
import com.limelight.nvstream.http.NvHTTP;
import com.maplehugs.duskshine.mobile.Mobile;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

// Glue between Moonlight and the duskshine Go core (mesh + pairing).
public final class Duskshine {
    public static final String DEFAULT_SERVER = "https://ds.5maple.com";

    private static final Set<String> added = new HashSet<>();
    private static Thread syncThread;

    private Duskshine() {}

    public static String dir(Context c) {
        return c.getFilesDir().getAbsolutePath() + "/duskshine";
    }

    public static String deviceName() {
        return Build.MODEL;
    }

    // The per-app Android id survives reinstalls, so signing in again replaces this phone's old entry.
    public static void identify(Context c) {
        String id = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ANDROID_ID);
        Mobile.setDevice(id == null ? "" : id, Locale.getDefault().getLanguage());
    }

    public static boolean loggedIn(Context c) {
        return Mobile.loggedIn(dir(c));
    }

    // Brings the mesh up and keeps the account's devices in Moonlight's PC list.
    public static synchronized void startSync(final Context c, final ComputerManagerService.ComputerManagerBinder binder) {
        if (syncThread != null) {
            return;
        }
        syncThread = new Thread(() -> {
            try {
                Mobile.start(dir(c));
            } catch (Exception e) {
                LimeLog.warning("duskshine start: " + e);
                synchronized (Duskshine.class) {
                    syncThread = null;
                }
                return;
            }
            while (!Thread.interrupted()) {
                try {
                    JSONArray devices = new JSONArray(Mobile.devices());
                    for (int i = 0; i < devices.length(); i++) {
                        JSONObject d = devices.getJSONObject(i);
                        String addr = d.getString("address");
                        if (!d.getBoolean("online") || added.contains(addr)) {
                            continue;
                        }
                        // "127.x.y.z" or "127.x.y.z:port"
                        String host = addr;
                        int port = NvHTTP.DEFAULT_HTTP_PORT;
                        int colon = addr.indexOf(':');
                        if (colon > 0) {
                            host = addr.substring(0, colon);
                            port = Integer.parseInt(addr.substring(colon + 1));
                        }
                        ComputerDetails details = new ComputerDetails();
                        details.manualAddress = new ComputerDetails.AddressTuple(host, port);
                        // fails while the device isn't hosting; we'll try again next round
                        if (binder.addComputerBlocking(details)) {
                            added.add(addr);
                        }
                    }
                    Thread.sleep(10000);
                } catch (InterruptedException e) {
                    return;
                } catch (Exception e) {
                    LimeLog.warning("duskshine sync: " + e);
                    try {
                        Thread.sleep(10000);
                    } catch (InterruptedException ie) {
                        return;
                    }
                }
            }
        });
        syncThread.start();
    }

    // Has the host type pin into its Sunshine while Moonlight's pairing runs.
    // Returns false if address isn't a duskshine device (then the user enters the PIN by hand).
    public static boolean isDuskshine(String address) {
        return address != null && address.startsWith("127.") && !address.equals("127.0.0.1");
    }

    public static void autoPin(final String address, final String pin) {
        new Thread(() -> {
            for (int i = 0; i < 30; i++) {
                try {
                    Thread.sleep(1000);
                    if ("ok".equals(Mobile.requestPin(address, pin, deviceName()))) {
                        return;
                    }
                } catch (InterruptedException e) {
                    return;
                } catch (Exception e) {
                    LimeLog.warning("duskshine pin: " + e);
                    return;
                }
            }
        }).start();
    }
}
