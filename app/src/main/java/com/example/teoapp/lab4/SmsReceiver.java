package com.example.teoapp.lab4;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.Locale;

public class SmsReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        ArrayList<String> addresses = new ArrayList<>();

        // đọc các đoạn SMS trong intent
        for (SmsMessage sms : Telephony.Sms.Intents.getMessagesFromIntent(intent)) {
            String body = sms.getMessageBody();
            String from = sms.getDisplayOriginatingAddress();

            if (!TextUtils.isEmpty(body)
                    && body.toLowerCase(Locale.US).contains("are you ok?")) {
                addresses.add(from);
            }
        }

        if (addresses.isEmpty()) return;

        if (Lab4MainActivity.isRunning) {
            // TH1: app đang mở → phát broadcast nội bộ cho MainActivity
            Intent i = new Intent(Lab4MainActivity.ACTION_FORWARD_ADDRESSES);
            i.putStringArrayListExtra(Lab4MainActivity.SMS_MESSAGE_ADDRESS_KEY, addresses);
            i.setPackage(context.getPackageName()); // giới hạn CHỈ trong app → tránh unprotected broadcast
            context.sendBroadcast(i);
        } else {
            // TH2: app đang tắt → khởi động MainActivity + đính kèm danh sách số
            Intent iMain = new Intent(context, Lab4MainActivity.class);
            iMain.putStringArrayListExtra(Lab4MainActivity.SMS_MESSAGE_ADDRESS_KEY, addresses);
            iMain.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(iMain);
        }
    }
}
