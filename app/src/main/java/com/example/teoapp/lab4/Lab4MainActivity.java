package com.example.teoapp.lab4;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import androidx.core.content.ContextCompat;// dùng Context.RECEIVER_*
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.teoapp.R;

import java.util.ArrayList;
import java.util.concurrent.locks.ReentrantLock;

public class Lab4MainActivity extends AppCompatActivity {

    // trạng thái chạy của activity để SmsReceiver biết app đang mở hay tắt
    public static boolean isRunning = false;

    // action & key dùng để forward danh sách số điện thoại
    public static final String ACTION_FORWARD_ADDRESSES =
            "com.example.teoapp.ACTION_FORWARD_ADDRESSES";
    public static final String SMS_MESSAGE_ADDRESS_KEY = "addresses";

    private static final int REQ_PERMS = 2002;

    private ReentrantLock reentrantLock;
    private Switch swAutoResponse;
    private LinearLayout llButtons;
    private Button btnSafe, btnMayday;
    private ArrayList<String> requesters;
    private ArrayAdapter<String> adapter;
    private ListView lvMessages;
    private BroadcastReceiver forwardReceiver;

    private SharedPreferences.Editor editor;
    private SharedPreferences sharedPreferences;
    private static final String PREF_NAME = "lab4_pref";
    private static final String AUTO_RESPONSE = "auto_response";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lab4_main);

        // ánh xạ view
        swAutoResponse = findViewById(R.id.sw_auto_response);
        llButtons      = findViewById(R.id.ll_buttons);
        btnSafe        = findViewById(R.id.btn_safe);
        btnMayday      = findViewById(R.id.btn_mayday);
        lvMessages     = findViewById(R.id.lv_messages);

        // biến, adapter, pref
        reentrantLock = new ReentrantLock();
        sharedPreferences = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        editor = sharedPreferences.edit();

        requesters = new ArrayList<>();
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, requesters);
        lvMessages.setAdapter(adapter);

        boolean isAuto = sharedPreferences.getBoolean(AUTO_RESPONSE, false);
        swAutoResponse.setChecked(isAuto);
        llButtons.setVisibility(isAuto ? LinearLayout.GONE : LinearLayout.VISIBLE);

        // sự kiện
        btnSafe.setOnClickListener(v -> respond(true));
        btnMayday.setOnClickListener(v -> respond(false));
        swAutoResponse.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton buttonView, boolean checked) {
                llButtons.setVisibility(checked ? LinearLayout.GONE : LinearLayout.VISIBLE);
                editor.putBoolean(AUTO_RESPONSE, checked).apply();
            }
        });

        // receiver nội bộ để nhận danh sách SĐT do SmsReceiver chuyển vào
        forwardReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                if (ACTION_FORWARD_ADDRESSES.equals(intent.getAction())) {
                    ArrayList<String> addresses =
                            intent.getStringArrayListExtra(SMS_MESSAGE_ADDRESS_KEY);
                    processReceiveAddresses(addresses);
                }
            }
        };

        ensurePermissions();

        // nếu app được khởi động bởi SmsReceiver (TH2 – app đang tắt)
        Intent i = getIntent();
        if (i != null && i.hasExtra(SMS_MESSAGE_ADDRESS_KEY)) {
            processReceiveAddresses(i.getStringArrayListExtra(SMS_MESSAGE_ADDRESS_KEY));
        }
    }

    private void ensurePermissions() {
        ArrayList<String> need = new ArrayList<>();
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS)
                != PackageManager.PERMISSION_GRANTED) need.add(Manifest.permission.RECEIVE_SMS);
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) need.add(Manifest.permission.SEND_SMS);
        if (!need.isEmpty()) {
            ActivityCompat.requestPermissions(this, need.toArray(new String[0]), REQ_PERMS);
        }
    }

    /** cập nhật UI + tự trả lời nếu bật Auto */
    private void processReceiveAddresses(ArrayList<String> addresses) {
        if (addresses == null || addresses.isEmpty()) return;

        reentrantLock.lock();
        try {
            for (String a : addresses) {
                if (!requesters.contains(a)) requesters.add(a);
            }
            adapter.notifyDataSetChanged();

            if (swAutoResponse.isChecked()) {
                ArrayList<String> copy = new ArrayList<>(requesters);
                for (String to : copy) {
                    try {
                        SmsManager.getDefault().sendTextMessage(
                                to, null,
                                getString(R.string.i_am_safe_and_well_worry_not),
                                null, null
                        );
                        requesters.remove(to);
                    } catch (Exception ignored) {}
                }
                adapter.notifyDataSetChanged();
            }
        } finally {
            reentrantLock.unlock();
        }
    }

    /** trả lời thủ công 1 số đầu danh sách */
    private void respond(boolean isSafe) {
        if (requesters.isEmpty()) return;
        String to = requesters.remove(0);
        adapter.notifyDataSetChanged();

        String msg = isSafe
                ? getString(R.string.i_am_safe_and_well_worry_not)
                : getString(R.string.tell_my_mother_i_love_her);

        try {
            SmsManager.getDefault().sendTextMessage(to, null, msg, null, null);
            Toast.makeText(this, "Replied to " + to, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Send failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        isRunning = true;

        IntentFilter f = new IntentFilter(ACTION_FORWARD_ADDRESSES);

        // Android 13/14 yêu cầu cờ RECEIVER_* — dùng ContextCompat để gọn và an toàn
        // Nội bộ app => NOT_EXPORTED
        ContextCompat.registerReceiver(
                this,
                forwardReceiver,
                f,
                ContextCompat.RECEIVER_NOT_EXPORTED
        );
    }

    @Override
    protected void onStop() {
        super.onStop();
        isRunning = false;
        unregisterReceiver(forwardReceiver);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] perms, @NonNull int[] res) {
        super.onRequestPermissionsResult(requestCode, perms, res);
    }
}
