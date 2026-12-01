package com.stradaos.launcher;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.io.*;
import java.util.*;
import java.util.zip.*;

/** Static artwork from MTZ clock/widget packages, rendered with a native clock. */
final class MtzWidget extends View {
    private final Paint paint = new Paint(3);
    private final Bitmap art;
    private final int mode, color;
    MtzWidget(Context c, Bitmap art, int mode, int color) {
        super(c); this.art=art; this.mode=mode; this.color=color;
        setContentDescription(mode==1?"Relógio analógico":mode==2?"Data":"Relógio digital");
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w=getWidth(), h=getHeight(), r=Math.min(w,h)*.44f;
        if(art!=null){paint.setColor(Color.WHITE);canvas.drawBitmap(art,null,new RectF(0,0,w,h),paint);}
        Calendar now=Calendar.getInstance();
        paint.setColor(color);paint.setTextAlign(Paint.Align.CENTER);
        if(mode==1){
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(2,r*.035f));
            canvas.drawCircle(w/2,h/2,r,paint);
            for(int i=0;i<12;i++){double a=i*Math.PI/6;canvas.drawLine(w/2+(float)Math.sin(a)*r*.85f,h/2-(float)Math.cos(a)*r*.85f,w/2+(float)Math.sin(a)*r,h/2-(float)Math.cos(a)*r,paint);}
            hand(canvas,w/2,h/2,r*.55f,(now.get(Calendar.HOUR)+now.get(Calendar.MINUTE)/60f)*30,r*.07f);
            hand(canvas,w/2,h/2,r*.78f,now.get(Calendar.MINUTE)*6,r*.045f);
            paint.setStyle(Paint.Style.FILL);
        }else{
            String pattern=mode==2?"EEE, dd/MM":android.text.format.DateFormat.is24HourFormat(getContext())?"HH:mm":"h:mm a";
            String label=new java.text.SimpleDateFormat(pattern,Locale.getDefault()).format(now.getTime());
            paint.setTextSize(Math.min(h*.45f,w/(label.length()*.62f)));
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            canvas.drawText(label,w/2,h/2-(paint.ascent()+paint.descent())/2,paint);
        }
        if(isShown())postInvalidateDelayed(1000);
    }
    private void hand(Canvas c,float x,float y,float len,float angle,float stroke){
        double a=Math.toRadians(angle);paint.setStrokeWidth(stroke);c.drawLine(x,y,x+(float)Math.sin(a)*len,y-(float)Math.cos(a)*len,paint);
    }
    static Bitmap read(InputStream input) throws IOException {
        if(input==null)throw new IOException("Arquivo indisponível");
        return scan(input,new long[2],false);
    }
    private static Bitmap scan(InputStream input,long[] budget,boolean nested)throws IOException{
        try(ZipInputStream z=new ZipInputStream(input)){
            ZipEntry e;byte[] buf=new byte[8192];
            while((e=z.getNextEntry())!=null){
                if(++budget[1]>4096)throw new IOException("Muitos recursos");
                String name=e.getName().toLowerCase(Locale.ROOT);
                boolean archive=!nested&&(name.equals("clock")||name.equals("widget")||name.equals("widgets")||name.equals("clock.zip")||name.equals("widgets.zip"));
                boolean image=!e.isDirectory()&&(nested||name.startsWith("clock/")||name.startsWith("widget/")||name.startsWith("widgets/"))&&name.matches(".*(background|bg|dial|face|preview)[^/]*\\.(png|jpg|jpeg|webp)");
                ByteArrayOutputStream out=archive||image?new ByteArrayOutputStream():null;int n;
                while((n=z.read(buf))!=-1){budget[0]+=n;if(budget[0]>100L*1024*1024)throw new IOException("Limite de extração");if(out!=null){if(out.size()+n>16*1024*1024)throw new IOException("Recurso grande");out.write(buf,0,n);}}
                if(archive){Bitmap b=scan(new ByteArrayInputStream(out.toByteArray()),budget,true);if(b!=null)return b;}
                if(image){byte[] data=out.toByteArray();BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(data,0,data.length,o);if(o.outWidth<=0||o.outHeight<=0||o.outWidth>8192||o.outHeight>8192)continue;o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>768)o.inSampleSize*=2;o.inJustDecodeBounds=false;Bitmap b=BitmapFactory.decodeByteArray(data,0,data.length,o);if(b!=null)return b;}
            }
        }
        return null;
    }
}
