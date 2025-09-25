package com.example.teoapp.lab1;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.teoapp.R;

public class Lab1MainActivity extends AppCompatActivity {

    private static final int REQ_SMS_PERM = 1001;
    private TextView tvContent;
    private BroadcastReceiver smsReceiver;
    private IntentFilter filter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lab1_main);

        tvContent = findViewById(R.id.tv_content);

        initBroadcastReceiver();
        ensureReceiveSmsPermission();
    }

    private void initBroadcastReceiver() {
        filter = new IntentFilter(Telephony.Sms.Intents.SMS_RECEIVED_ACTION);
        smsReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                for (SmsMessage m : Telephony.Sms.Intents.getMessagesFromIntent(intent)) {
                    String from = m.getDisplayOriginatingAddress();
                    String body = m.getMessageBody();
                    Toast.makeText(context, getString(R.string.you_have_a_new_message), Toast.LENGTH_SHORT).show();
                    tvContent.setText("From: " + from + "\nContent: " + body);
                }
            }
        };
    }

    private void ensureReceiveSmsPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.RECEIVE_SMS}, REQ_SMS_PERM);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (smsReceiver != null) registerReceiver(smsReceiver, filter);
    }

    @Override protected void onStop() {
        super.onStop();
        if (smsReceiver != null) unregisterReceiver(smsReceiver);
    }

    @Override
    public void onRequestPermissionsResult(int code, @NonNull String[] p, @NonNull int[] r) {
        super.onRequestPermissionsResult(code, p, r);
    }
}
