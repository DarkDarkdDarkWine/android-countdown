package cn.local.daysnote;

import android.app.*;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.List;

public final class MainActivity extends Activity {
    private static final int W=-2, M=-1, INK=0xff173d36, FOREST=0xff11584e, PAPER=0xfff6f6f0,
        WHITE=0xffffffff, SUB=0xff647973, SOFT=0xffe4efe9, ORANGE=0xffbf4a30, RULE=0xffebeee9;
    private static final DateTimeFormatter FULL=DateTimeFormatter.ofPattern("yyyy年M月d日  E",Locale.CHINA);
    private static final DateTimeFormatter MD=DateTimeFormatter.ofPattern("M月d日  E",Locale.CHINA);
    private ScrollView scroll;
    private LinearLayout page;
    private LocalDate today;
    private File pending;
    private final Handler timer=new Handler(Looper.getMainLooper());
    private final Runnable checkDay=new Runnable(){
        public void run(){
            if(!LocalDate.now().equals(today)) draw();
            timer.postDelayed(this,30000);
        }
    };
    private int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private LinearLayout box(boolean horizontal){
        LinearLayout b=new LinearLayout(this);
        b.setOrientation(horizontal?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        if(horizontal){ b.setGravity(Gravity.CENTER_VERTICAL); b.setBaselineAligned(false); }
        return b;
    }
    private void pad(View v,int l,int t,int r,int b){ v.setPadding(dp(l),dp(t),dp(r),dp(b)); }
    private void add(LinearLayout b,View v,int width,int height){
        b.addView(v,new LinearLayout.LayoutParams(width<0?width:dp(width),height<0?height:dp(height)));
    }
    private void grow(LinearLayout b,View v){ b.addView(v,new LinearLayout.LayoutParams(0,W,1f)); }
    private void gap(LinearLayout b,int amount){add(b,new Space(this),amount,amount);}
    private TextView txt(String s,float size,int color,boolean bold){
        TextView v=new TextView(this);
        v.setText(s);v.setTextSize(size);v.setTextColor(color);
        if(bold) v.setTypeface(Typeface.create("sans-serif-medium",Typeface.BOLD));
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setIncludeFontPadding(false);
        return v;
    }
    private Drawable panel(int color,int radius){
        GradientDrawable d=new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius));return d;
    }
    private void clickable(View v,Drawable bg,int radius,View.OnClickListener action){
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x281c8a74),bg,panel(WHITE,radius)));
        v.setOnClickListener(action);
    }
    private TextView pill(String s,int fg,int bg,View.OnClickListener action){
        TextView v=txt(s,14,fg,true);
        v.setGravity(Gravity.CENTER);pad(v,14,10,14,10);v.setMinHeight(dp(42));
        clickable(v,panel(bg,22),22,action);return v;
    }
    private void rule(LinearLayout b){
        View v=new View(this);v.setBackgroundColor(RULE);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(M,dp(1));lp.setMargins(dp(16),0,dp(16),0);
        b.addView(v,lp);
    }
    private void toast(String message){Toast.makeText(this,message,Toast.LENGTH_SHORT).show();}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        File dir=getExternalFilesDir(null);
        if(dir!=null) pending=new File(dir,"DaysNote-import.json");
        scroll=new ScrollView(this); scroll.setBackgroundColor(PAPER);
        scroll.setVerticalScrollBarEnabled(false);scroll.setFillViewport(true);
        scroll.setOnApplyWindowInsetsListener((v,in)->{
            v.setPadding(in.getSystemWindowInsetLeft(),in.getSystemWindowInsetTop(),
                    in.getSystemWindowInsetRight(),in.getSystemWindowInsetBottom());
            return in;
        });
        page=box(false);
        pad(page,20,18,20,30);
        scroll.addView(page,new ScrollView.LayoutParams(M,W,Gravity.CENTER_HORIZONTAL));
        setContentView(scroll);
    }
    @Override protected void onResume(){
        super.onResume();draw();timer.postDelayed(checkDay,30000);
        DaysWidget.refresh(this);
    }
    @Override protected void onPause(){
        timer.removeCallbacks(checkDay);super.onPause();
    }
    private String left(long n){return n==0?"今天":n==1?"明天":(n<0?"已过 ":"")+Math.abs(n)+" 天";}
    private String desc(Event e,LocalDate next){
        String note=MD.format(next);
        if(e.lunar) note+="  ·  农历"+e.dateLabel().split("年",2)[1];
        else if(e.repeat>0) note+="  ·  "+e.repeatLabel();
        else note=FULL.format(next);
        return note;
    }
    private void draw(){
        today=LocalDate.now();page.removeAllViews();
        List<Event> all;
        try{all=Store.ordered(Store.all(this),today);}
        catch(Exception ex){add(page,txt("读取失败，已保留原始数据",17,ORANGE,true),M,W);return;}
        LinearLayout bar=box(true),mast=box(false);
        add(mast,txt("倒数日",29,INK,true),M,W);
        gap(mast,5);add(mast,txt(FULL.format(today),13,SUB,false),M,W);
        grow(bar,mast);
        add(bar,pill("小组件",FOREST,WHITE,v->preview()),W,W);
        gap(bar,9);
        TextView plus=pill("＋",WHITE,FOREST,v->edit(null));plus.setContentDescription("添加倒数日");
        plus.setTextSize(24);pad(plus,0,0,0,0);add(bar,plus,44,44);
        add(page,bar,M,W);gap(page,21);
        if(pending!=null && pending.isFile()){
            add(page,pill("导入换机数据",WHITE,FOREST,v->load(null)),M,W);gap(page,14);
        }
        if(all.isEmpty()){
            LinearLayout empty=box(false);pad(empty,22,26,22,56);empty.setBackground(new Landscape());
            add(empty,txt("下一个重要日子",23,WHITE,true),M,W);
            gap(empty,18);add(empty,pill("＋  添加倒数日",FOREST,WHITE,v->edit(null)),W,W);
            add(page,empty,M,W);
        }
        LinearLayout group=null;boolean past=false;
        for(int i=0;i<all.size();i++){
            Event e=all.get(i);
            LocalDate next=e.next(today);
            if(i==0 && next!=null){
                hero(e,next);continue;
            }
            if(group==null || (!past && next==null)){
                past=next==null;
                gap(page,25);
                LinearLayout section=box(true);
                grow(section,txt(past?"已过去":"接下来",18,INK,true));
                if(!past) add(section,txt("按日期排列",12,SUB,false),W,W);
                pad(section,3,0,3,0);add(page,section,M,W);gap(page,12);
                group=box(false);group.setBackground(panel(WHITE,22));add(page,group,M,W);
            }
            if(group.getChildCount()>0) rule(group);
            row(group,e,next==null?e.origin():next);
        }
        gap(page,18);
        LinearLayout footer=box(true);footer.setGravity(Gravity.CENTER);
        add(footer,txt("共 "+all.size()+" 个日子",13,SUB,false),W,W);
        gap(footer,6);add(footer,txt("·",14,SUB,false),W,W);
        TextView backup=pill("本地备份",SUB,Color.TRANSPARENT,v->backup());
        pad(backup,7,7,7,7);backup.setTextSize(13);
        add(footer,backup,W,W);add(page,footer,M,W);
    }
    private void hero(Event e,LocalDate date){
        LinearLayout card=box(false);
        clickable(card,new Landscape(),24,v->edit(e));pad(card,22,20,20,22);
        long n=ChronoUnit.DAYS.between(today,date);
        LinearLayout top=box(true);
        grow(top,txt((e.star?"★  ":"")+e.title,21,WHITE,true));
        gap(top,6);TextView tag=txt("最近",12,0xfff3f9f5,true);
        tag.setBackground(panel(0x24ffffff,14));pad(tag,10,5,10,5);add(top,tag,W,W);
        add(card,top,M,W);gap(card,14);
        LinearLayout count=box(true);count.setGravity(Gravity.BOTTOM);
        if(n>1){
            TextView a=txt("还有",15,0xffd4e7da,false);pad(a,0,0,8,8);add(count,a,W,W);
            TextView num=txt(String.valueOf(n),n>9999?39:54,0xfffff3d7,true);
            add(count,num,W,W);
            TextView day=txt("天",17,0xfffff3d7,true);pad(day,8,0,0,8);add(count,day,W,W);
        }else add(count,txt(left(n),40,0xfffff3d7,true),W,W);
        add(card,count,M,W);gap(card,10);
        add(card,txt(FULL.format(date),14,0xffe2f1e7,false),M,W);
        if(e.lunar){gap(card,4); add(card,txt("农历"+e.dateLabel().split("年",2)[1],13,0xffe2f1e7,false),M,W);}
        add(page,card,M,W);
    }
    private void row(LinearLayout group,Event e,LocalDate date){
        long n=ChronoUnit.DAYS.between(today,date);
        LinearLayout r=box(true),mid=box(false);
        TextView title=txt((e.star?"★  ":"")+e.title,17,INK,true);
        title.setMaxLines(2);title.setEllipsize(TextUtils.TruncateAt.END);
        add(mid,title,M,W);gap(mid,6);
        add(mid,txt(desc(e,date),13,SUB,false),M,W);
        grow(r,mid);gap(r,9);
        int color=n<0?SUB:n<=30?ORANGE:FOREST;
        if(n<=1) add(r,txt(left(n),n<0?15:20,color,true),W,W);
        else {
            LinearLayout right=box(true);
            right.setGravity(Gravity.BOTTOM);
            add(right,txt(String.valueOf(n),n>9999?20:25,color,true),W,W);
            TextView t=txt("天",14,color,true);pad(t,4,0,0,3);add(right,t,W,W);
            add(r,right,W,W);
        }
        pad(r,17,16,17,16);
        clickable(r,null,18,v->edit(e));add(group,r,M,W);
    }
    private Dialog sheet(String title,LinearLayout body){
        Dialog d=new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root=box(false);root.setBackground(panel(PAPER,24));
        pad(root,20,18,20,22);
        LinearLayout head=box(true);
        grow(head,txt(title,21,INK,true));
        TextView close=pill("×",SUB,0xffe9ece7,v->d.dismiss());
        close.setContentDescription("关闭");close.setTextSize(22);pad(close,0,0,0,0);
        add(head,close,38,38);add(root,head,M,W);gap(root,18);
        add(root,body,M,W);
        ScrollView s=new ScrollView(this);
        s.setVerticalScrollBarEnabled(false);s.addView(root);
        d.setContentView(s);
        Window w=d.getWindow();w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        w.setDimAmount(.38f);d.setCanceledOnTouchOutside(true);d.show();
        w.setLayout(Math.min(dp(480),getResources().getDisplayMetrics().widthPixels-dp(24)),W);
        return d;
    }
    private void preview(){
        LinearLayout b=box(false);
        FrameLayout holder=new FrameLayout(this);
        holder.setBackground(panel(0xffdbe9db,24));pad(holder,8,8,8,8);
        add(b,holder,M,192);
        Runnable update=()->{
            holder.removeAllViews();
            int width=Math.round(getResources().getDisplayMetrics().widthPixels/getResources().getDisplayMetrics().density);
            holder.addView(DaysWidget.preview(this,Math.min(width-80,424),176),M,M);
        };
        update.run();
        gap(b,10);
        CheckBox check=new CheckBox(this);
        check.setText("仅显示标星的日子");check.setTextColor(INK);check.setTextSize(15);
        check.setChecked(Store.onlyStarred(this));
        check.setOnCheckedChangeListener((v,yes)->{Store.onlyStarred(this,yes);update.run();});
        add(b,check,M,W);gap(b,10);
        TextView desc=txt("按时间显示最近 3 个日子。长按桌面空白处，在「小部件」中找到「倒数日」即可添加。",14,SUB,false);
        desc.setLineSpacing(dp(3),1);add(b,desc,M,W);
        AppWidgetManager mgr=AppWidgetManager.getInstance(this);
        if(mgr.isRequestPinAppWidgetSupported()){
            gap(b,18);
            add(b,pill("添加到桌面",WHITE,FOREST,v->{
                try {
                    if(mgr.requestPinAppWidget(new ComponentName(this,DaysWidget.class),null,null)) return;
                } catch(RuntimeException ignored) { }
                toast("请从桌面的小部件列表添加");
            }),M,W);
        }
        sheet("桌面小组件  4 × 2",b);
    }
    private TextView field(LinearLayout box,String label,View.OnClickListener act){
        LinearLayout r=box(true);pad(r,15,14,15,14);
        add(r,txt(label,15,SUB,false),W,W);gap(r,9);
        TextView value=txt("",15,INK,true);value.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        grow(r,value);gap(r,8);add(r,txt("›",22,SUB,false),W,W);
        clickable(r,null,16,act);add(box,r,M,W);return value;
    }
    private void edit(Event src){
        Event e;
        if(src==null){
            e=new Event(); e.year=today.getYear();e.month=today.getMonthValue();e.day=today.getDayOfMonth();
        }else{
            try{e=Event.parse(src.json());}catch(Exception bad){toast("无法读取这个日子");return;}
        }
        LinearLayout b=box(false);
        EditText name=new EditText(this);name.setTextSize(18);name.setSingleLine(true);
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
        name.setTextColor(INK);name.setText(e.title);name.setSelection(e.title.length());
        name.setBackground(panel(WHITE,15));name.setHint("要记住的日子");name.setHintTextColor(0xff879692);
        pad(name,15,15,15,15);add(b,name,M,W);gap(b,12);
        LinearLayout settings=box(false);settings.setBackground(panel(WHITE,16));add(b,settings,M,W);
        final TextView hint=txt("",14,FOREST,false);
        final TextView[] values=new TextView[2];
        Runnable update=()->{
            values[0].setText(e.dateLabel());values[1].setText(e.repeatLabel());
            LocalDate date=e.next(LocalDate.now());
            if(date==null) hint.setText("已过去  ·  "+FULL.format(e.origin()));
            else hint.setText((e.repeat==0?"目标日":"下一次")+"   "+FULL.format(date)+"   ·   "+left(ChronoUnit.DAYS.between(LocalDate.now(),date)));
        };
        values[0]=field(settings,"日期",v->DateWheel.show(this,e,update));
        rule(settings);
        values[1]=field(settings,"重复",v->{
            String[] names={"不重复","每年","每月","每周","每天"};
            new AlertDialog.Builder(this).setTitle("重复").setSingleChoiceItems(names,e.repeat,
                    (d,i)->{e.repeat=i;update.run();d.dismiss();}).setNegativeButton("取消",null).show();
        });
        rule(settings);CheckBox star=new CheckBox(this);star.setChecked(e.star);star.setText("标为重要");
        star.setTextSize(15);star.setTextColor(INK);LinearLayout wrap=box(true);pad(wrap,9,5,9,5);
        add(wrap,star,M,W);add(settings,wrap,M,W);
        pad(hint,3,14,0,18);add(b,hint,M,W);update.run();
        Dialog dialog=sheet(src==null?"添加倒数日":"编辑倒数日",b);
        LinearLayout controls=box(true);
        if(src!=null){
            add(controls,pill("删除",ORANGE,0xfff8e9de,v->{
                new AlertDialog.Builder(this).setTitle("删除这个日子？").setMessage(src.title)
                    .setNegativeButton("取消",null).setPositiveButton("删除",(d,i)->{
                        try{
                            List<Event> list=Store.all(this);list.removeIf(x->x.id.equals(src.id));
                            Store.save(this,list);dialog.dismiss();draw();
                        }catch(Exception err){toast("未能删除，请重试");}
                    }).show();
            }),W,W);gap(controls,12);
        }
        grow(controls,pill("保存",WHITE,FOREST,v->{
            e.title=name.getText().toString().trim();e.star=star.isChecked();
            if(e.title.isEmpty()){name.setError("请填写名称");return;}
            try{
                List<Event> list=Store.all(this);
                if(src!=null) list.removeIf(x->x.id.equals(src.id));
                for(Event x:list) if(Store.same(x,e)){name.setError("这个日子已存在");return;}
                if(list.size()>=500){toast("最多保存 500 个日子");return;}
                list.add(e);Store.save(this,list);dialog.dismiss();draw();scroll.scrollTo(0,0);
            }catch(Exception ex){toast("未能保存，请检查存储空间");}
        }));add(b,controls,M,W);
    }
    private void backup(){
        new AlertDialog.Builder(this).setTitle("本地备份")
            .setItems(new String[]{"导出倒数日文件","从倒数日文件导入"},(d,i)->{
                try{
                    Intent it=new Intent(i==0?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT)
                        .setType(i==0?"application/json":"*/*").addCategory(Intent.CATEGORY_OPENABLE);
                    if(i==0) it.putExtra(Intent.EXTRA_TITLE,"倒数日-"+today+".json");
                    startActivityForResult(it,i+10);
                }catch(ActivityNotFoundException ex){ toast("未找到可用的文件管理器");}
            }).show();
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(result!=RESULT_OK || data==null || data.getData()==null) return;
        Uri uri=data.getData();
        if(!"content".equals(uri.getScheme())){toast("无法访问这个位置");return;}
        if(request==11) load(uri);
        if(request==10){
            try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                out.write(Store.encode(Store.all(this)).getBytes(StandardCharsets.UTF_8));
                out.flush();
            }catch(Exception ex){toast("未能写入，请选择其他位置");return;}
            toast("备份已保存");
        }
    }
    private void load(Uri uri){
        try(InputStream in=uri==null?new FileInputStream(pending):getContentResolver().openInputStream(uri)){
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            byte[] buf=new byte[8192];int n;
            while((n=in.read(buf))!=-1){
                if(bytes.size()+n>1024*1024) throw new IOException();
                bytes.write(buf,0,n);
            }
            List<Event> incoming=Store.decode(bytes.toString("UTF-8"));
            List<Event> combined=Store.all(this);int initial=combined.size();
            for(Event e:incoming){
                boolean duplicate=false;
                for(Event x:combined) if(Store.same(x,e)){duplicate=true;break;}
                if(!duplicate) combined.add(e);
            }
            int count=combined.size()-initial;
            if(count==0){toast("没有新的日子");return;}
            if(combined.size()>500){toast("导入后超出 500 个日子");return;}
            String msg="将新增 "+count+" 个日子，保留现有记录。";
            if(incoming.size()!=count) msg+="已跳过 "+(incoming.size()-count)+" 个重复项。";
            new AlertDialog.Builder(this).setTitle("导入倒数日").setMessage(msg)
                .setNegativeButton("取消",null).setPositiveButton("导入",(d,i)->{
                    try {
                        Store.save(this,combined);
                        if(uri==null && pending!=null) pending.delete();
                        draw();scroll.scrollTo(0,0);toast("已导入 "+count+" 个日子");
                    }catch(Exception ex){toast("无法保存，请检查存储空间");}
                }).show();
        }catch(Exception ex){toast("无法识别，请选择倒数日备份文件");}
    }
}
