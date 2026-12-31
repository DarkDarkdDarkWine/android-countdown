package cn.local.daysnote;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

final class Store {
    private static SharedPreferences prefs(Context c){
        return c.getSharedPreferences("journal", Context.MODE_PRIVATE);
    }
    static boolean onlyStarred(Context c){ return prefs(c).getBoolean("stars",false); }
    static void onlyStarred(Context c, boolean b){
        prefs(c).edit().putBoolean("stars",b).apply();
        DaysWidget.refresh(c);
    }
    static List<Event> decode(String raw) throws JSONException {
        JSONObject data=new JSONObject(raw);
        if(!"daysnote".equals(data.getString("format")) || data.getInt("version")!=1)
            throw new JSONException("文件格式不符");
        JSONArray items=data.getJSONArray("events");
        if(items.length()>500) throw new JSONException("最多支持 500 个日子");
        List<Event> result=new ArrayList<>();
        Set<String> ids=new HashSet<>();
        for(int i=0;i<items.length();i++){
            JSONObject entry=items.getJSONObject(i);
            Event e=Event.parse(entry);
            e.title=e.title.trim();
            if(e.title.length()==0 || e.title.length()>80 || e.year<1900 || e.year>2200 ||
                    e.id.length()>100 || !ids.add(e.id)) throw new JSONException("条目信息不完整");
            result.add(e);
        }
        return result;
    }
    static String encode(List<Event> list) throws JSONException {
        JSONArray items=new JSONArray();
        for(Event e:list) items.put(e.json());
        return new JSONObject().put("format","daysnote").put("version",1).put("events",items).toString();
    }
    static List<Event> all(Context c) {
        String s=prefs(c).getString("items",null);
        if(s==null) return new ArrayList<>();
        try{return decode(s);}
        catch(JSONException ex){throw new IllegalStateException("数据无法读取，原始数据已保留",ex);}
    }
    static void save(Context c, List<Event> list) throws JSONException, IOException {
        String raw=encode(list);
        if(raw.getBytes(StandardCharsets.UTF_8).length>1024*1024) throw new IOException("数据过大");
        decode(raw);
        SharedPreferences p=prefs(c);
        String old=p.getString("items",null);
        if(!p.edit().putString("items",raw).commit()){
            p.edit().putString("items",old).commit();
            throw new IOException("存储空间不足");
        }
        DaysWidget.refresh(c);
    }
    static boolean same(Event a, Event b) {
        return a.id.equals(b.id) || (a.title.equals(b.title) && a.year==b.year &&
            a.month==b.month && a.day==b.day && a.lunar==b.lunar &&
            a.leap==b.leap && a.repeat==b.repeat);
    }
    static List<Event> ordered(List<Event> list,LocalDate today){
        Map<Event,LocalDate> dates=new HashMap<>();
        for(Event e:list) dates.put(e,e.next(today));
        Collections.sort(list,(a,b)->{
            LocalDate d=dates.get(a), f=dates.get(b);
            if(d==null && f==null) return b.origin().compareTo(a.origin());
            if(d==null) return 1;
            if(f==null) return -1;
            int cmp=d.compareTo(f);
            return cmp==0?Boolean.compare(b.star,a.star):cmp;
        });
        return list;
    }
    static List<Event> upcoming(Context c,boolean onlyStars){
        LocalDate today=LocalDate.now();
        List<Event> list;
        try { list=all(c); } catch(IllegalStateException ex) { return Collections.emptyList(); }
        list.removeIf(e->(onlyStars && !e.star) || e.next(today)==null);
        return ordered(list,today);
    }
}
