package com.xiaoju.basetech.util;

import java.util.Calendar;
import java.util.Date;

public class TimeUtils {


    public static Long getTimeStamp(){
        Long currentTimestamps = System.currentTimeMillis();
        Long oneDayTimestamps = Long.valueOf(60 * 60 * 24 * 10000);
        return currentTimestamps - (currentTimestamps + 60 * 60 * 8 * 1000) % oneDayTimestamps;
    }
    public static Date getDayDate(Date date,int days){
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        calendar.add(Calendar.DAY_OF_MONTH,days);
        return calendar.getTime();
    }

    public static Date getMinuteDate(Date date,int minnutes){
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        calendar.add(Calendar.MINUTE,minnutes);
        return calendar.getTime();
    }

    public static Date getSecendDate(Date date,int secends){
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        calendar.add(Calendar.SECOND,secends);
        return calendar.getTime();
    }
}
