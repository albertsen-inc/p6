package com.albertsen.project6;

import android.net.Uri;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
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

public class MainActivity extends AppCompatActivity {

    private OurMain ourMain;

    private MainScreenView mainScreenView;
    private ConnectScreenView connectScreenView;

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

        ourMain = new OurMain();
        ourMain.startConnectionServer();

        ourMain.setAuthenticationListener(fingerprints -> {
            runOnUiThread(() -> {
                PopupConnectionUI.showConnectionPopup(this, fingerprints, new PopupConnectionUI.OnActionListener() {
                    @Override
                    public void onAccept() {
                        ConnectionStateHandler.resolvePopup(State.ACCEPT);
                        mainScreenView.clearDevices();
                        for (Peer peer : ourMain.getPeers()) {
                            Connection cont = ourMain.getConnection(peer);
                            if (cont != null) mainScreenView.addDevice(peer);
                        }

                    }

                    @Override
                    public void onDenied() {
                        ConnectionStateHandler.resolvePopup(State.DENIED);
                        mainScreenView.clearDevices();
                        for (Peer peer : ourMain.getPeers()) {
                            Connection cont = ourMain.getConnection(peer);
                            if (cont != null) mainScreenView.addDevice(peer);

                        }
                    }
                });
            });
        });
        Logging.log("--------------------------------------------------------", Logging.LogLevel.info);
        File startFolder = FileSetupHelper.createStartFolder();
        File slutFolder =  FileSetupHelper.createSlutFolder();
        Logging.log("--------------------------------------------------------", Logging.LogLevel.info);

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

                            Logging.log("own profile: " + profile.getName() + "\n" + profile.getID() + "\n" + profile.getAddress(),

                                    Logging.LogLevel.info);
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

        super.onDestroy();

        ourMain.stopConnectionServer();
    }

    private void initMainScreen() {

        mainScreenView = new MainScreenView(this);

        mainScreenView.setOnFindDevicesClick(() -> {
            setContentView(connectScreenView);
        });

        mainScreenView.setOnOpenFileManagerClick(this::openAndroidFilePicker);

        mainScreenView.setOnSendFilesClick(() -> {
            for(Peer p: ourMain.getPeers()){
                if (ourMain.getConnection(p) == null) continue;
                ourMain.sendFiles(ourMain.getFolder(), ourMain.getConnection(p), FileSetupHelper.getPath());
            }
        });
    }

    private void initConnectScreen() {

        connectScreenView = new ConnectScreenView(this);

        connectScreenView.setOnBackClick(() -> {
            setContentView(mainScreenView);
        });

        connectScreenView.setOnScanClick(() -> {

            connectScreenView.addAvailableDevice(ourMain.getPeers());
        });

        connectScreenView.setBroadcastClick(ourMain::sendBroadcast);


        connectScreenView.setStartServerClick(()->{
            for (Peer peer: ourMain.getPeers()){
                if(ourMain.getConnection(peer) != null){
                    ourMain.recciveFile(ourMain.getConnection(peer),FileSetupHelper.getSlutPath());
                }
            }
        });

        connectScreenView.setOnStartListenerClick(ourMain::startListningForBroadCast);

        connectScreenView.setOnDeviceConnectListener(peer -> {

            ourMain.joinConnection(peer);

            runOnUiThread(() -> {
                mainScreenView.addDevice(peer);
                setContentView(mainScreenView);
            });
        });
    }

    private void openAndroidFilePicker() {

        filePickerLauncher.launch(new String[]{"*/*"});
    }
}
