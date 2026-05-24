package com.albertsen.project6;

import android.net.Uri;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.albertsen.core.dataObjs.Connection;
import com.albertsen.core.dataObjs.Folder;
import com.albertsen.core.dataObjs.Peer;
import com.albertsen.core.handlers.PeerHandler;
import com.albertsen.core.run.OurMain;
import com.albertsen.core.utilFunctions.ConnectionStateHandler;
import com.albertsen.core.utilFunctions.Logging;
import com.albertsen.core.utilFunctions.State;
import com.albertsen.project6.helpers.FileSetupHelper;
import com.albertsen.project6.ui.ConnectScreenView;
import com.albertsen.project6.ui.MainScreenView;
import com.albertsen.project6.ui.PopupConnectionUI;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class MainActivity extends AppCompatActivity {

    private static final int CONNECTION_SYNC_ATTEMPTS = 50;
    private static final long CONNECTION_SYNC_INTERVAL_MS = 100;

    private OurMain ourMain;

    private MainScreenView mainScreenView;
    private ConnectScreenView connectScreenView;

    private final Set<UUID> activeListeners = Collections.synchronizedSet(new HashSet<>());

    private final ArrayList<Uri> selectedFiles = new ArrayList<>();

    private final ActivityResultLauncher<String[]> filePickerLauncher = registerForActivityResult(new ActivityResultContracts.OpenMultipleDocuments(),

            uris -> {

                selectedFiles.clear();

                if (uris != null) {
                    selectedFiles.addAll(uris);
                }

                mainScreenView.setSelectedFileCount(selectedFiles.size());
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        Logging.log("MainActivity.onCreate called", Logging.LogLevel.info);

        ourMain = new OurMain();
        ourMain.startConnectionServer();

        ourMain.setAuthenticationListener(fingerprints -> {
            runOnUiThread(() -> {
                PopupConnectionUI.showConnectionPopup(this, fingerprints, new PopupConnectionUI.OnActionListener() {
                    @Override
                    public void onAccept() {
                        ourMain.getConnectionStateHandler().resolvePopup(State.ACCEPT);
                        showMainScreen();
                        waitForStoredConnections();

                    }

                    @Override
                    public void onDenied() {
                        ourMain.getConnectionStateHandler().resolvePopup(State.DENIED);
                        syncStoredConnectionsToMainScreen();
                    }
                });
            });
        });
        File startFolder = FileSetupHelper.createStartFolder();
        File slutFolder = FileSetupHelper.createSlutFolder();

        FileSetupHelper.createTestFiles(startFolder);

        ourMain.addFolder(new Folder("StartFolder", startFolder.getAbsolutePath()));

        ourMain.peerInit("per",

                new PeerHandler.InitCallback() {

                    @Override
                    public void onSuccess(Peer profile) {

                        runOnUiThread(() -> {

                            initMainScreen();
                            initConnectScreen();

                            setContentView(mainScreenView);
                            syncStoredConnectionsToMainScreen();

                            Logging.log("Profile initialized: " + profile.getName(), Logging.LogLevel.info);
                        });
                    }

                    @Override
                    public void onError(Exception e) {

                        runOnUiThread(() -> {

                            Logging.log("failed to init peer handler", Logging.LogLevel.error);
                        });
                    }
                });
    }

    @Override
    protected void onDestroy() {
        Logging.log("MainActivity.onDestroy called", Logging.LogLevel.info);
        super.onDestroy();

        ourMain.stopConnectionServer();
    }

    private void initMainScreen() {

        mainScreenView = new MainScreenView(this);

        mainScreenView.setOnFindDevicesClick(() -> {
            Logging.log("MainActivity: Find Devices button clicked", Logging.LogLevel.info);
            setContentView(connectScreenView);
        });

        mainScreenView.setOnOpenFileManagerClick(() -> {
            Logging.log("MainActivity: Open File Manager button clicked", Logging.LogLevel.info);
            this.openAndroidFilePicker();
        });

        mainScreenView.setOnSendFilesClick(() -> {
            Logging.log("MainActivity: Send Files button clicked", Logging.LogLevel.info);
            for (Peer p : ourMain.getPeers()) {
                if (ourMain.getConnection(p) == null) continue;
                ourMain.sendFiles(ourMain.getFolder(), ourMain.getConnection(p), FileSetupHelper.getPath());
            }
        });
    }

    private void initConnectScreen() {

        connectScreenView = new ConnectScreenView(this);

        connectScreenView.setOnBackClick(() -> {
            Logging.log("MainActivity: ConnectScreen Back button clicked", Logging.LogLevel.info);
            setContentView(mainScreenView);
        });

        Thread updateThread = getThread();
        updateThread.start();

        connectScreenView.setBroadcastClick(() -> {
            Logging.log("MainActivity: ConnectScreen Broadcast button clicked", Logging.LogLevel.info);
            ourMain.sendBroadcast();
        });


        connectScreenView.setOnStartListenerClick(() -> {
            Logging.log("MainActivity: ConnectScreen Start Listener button clicked", Logging.LogLevel.info);
            ourMain.startListningForBroadCast();
        });

        connectScreenView.setOnDeviceConnectListener(peer -> {
            Logging.log("MainActivity: Device connect listener triggered for peer: " + (peer != null ? peer.getName() : "null"), Logging.LogLevel.info);
            if (peer == null) return;

            ourMain.joinConnection(peer);
            showMainScreen();
            waitForStoredConnections();
        });
    }

    @NonNull
    private Thread getThread() {
        Thread updateThread = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                runOnUiThread(() -> {
                    if (connectScreenView != null) {
                        connectScreenView.addAvailableDevice(ourMain.getPeers());
                    }
                });
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
        updateThread.setName("PeerUpdateThread");
        return updateThread;
    }

    private void openAndroidFilePicker() {

        filePickerLauncher.launch(new String[]{"*/*"});
    }

    private void showMainScreen() {
        runOnUiThread(() -> {
            if (mainScreenView != null) {
                setContentView(mainScreenView);
            }
        });
    }

    private void waitForStoredConnections() {
        Thread connectionSyncThread = new Thread(() -> {
            try {
                for (int i = 0; i < CONNECTION_SYNC_ATTEMPTS; i++) {
                    syncStoredConnectionsToMainScreen();
                    Thread.sleep(CONNECTION_SYNC_INTERVAL_MS);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        connectionSyncThread.setName("ConnectionStoreSyncThread");
        connectionSyncThread.start();
    }

    private void syncStoredConnectionsToMainScreen() {
        for (Peer peer : ourMain.getPeers()) {
            Connection connection = ourMain.getConnection(peer);
            if (connection == null) continue;

            Peer connectedPeer = peer;
            Connection storedConnection = connection;

            startFileListenerIfNeeded(connectedPeer, storedConnection);
            runOnUiThread(() -> {
                if (mainScreenView != null) {
                    mainScreenView.addDevice(connectedPeer);
                }
            });
        }
    }

    private void startFileListenerIfNeeded(Peer peer, Connection connection) {
        if (activeListeners.add(peer.getID())) {
            Logging.log("MainActivity: Automatically starting file listener for peer: " + peer.getName(), Logging.LogLevel.info);
            ourMain.recciveFile(connection, FileSetupHelper.getSlutPath());
        }
    }
}
