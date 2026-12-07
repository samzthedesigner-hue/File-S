package com.samzthedesigner.officesuite;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Offline CSV spreadsheet. Formula support is intentionally limited to documented functions. */
public class SpreadsheetActivity extends Activity {
    private static final int OPEN=6201, SAVE=6202;
    private static final int ROWS=30, COLS=12;
    private final String[][] cells=new String[ROWS][COLS];
    private final String[][] values=new String[ROWS][COLS];
    private final EditText[][] inputs=new EditText[ROWS][COLS];
    private TableLayout table;
    private TextView status;
    private Uri current;
    private String name="Untitled spreadsheet";
    private int selectedRow=0, selectedCol=0;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_spreadsheet);
        table=findViewById(R.id.sheetTable); status=findViewById(R.id.sheetStatus);
        for(int r=0;r<ROWS;r++) for(int c=0;c<COLS;c++){cells[r][c]="";values[r][c]="";}
        findViewById(R.id.sheetBack).setOnClickListener(v->finish());
        findViewById(R.id.sheetOpen).setOnClickListener(v->open());
        findViewById(R.id.sheetSave).setOnClickListener(v->save());
        findViewById(R.id.sheetAddRow).setOnClickListener(v->addRow());
        findViewById(R.id.sheetRecalculate).setOnClickListener(v->{readGrid();calculate();renderValues();});
        buildGrid();
    }
    private void buildGrid(){
        table.removeAllViews();
        TableRow header=new TableRow(this);
        addHeader(header,"#");
        for(int c=0;c<COLS;c++) addHeader(header,colName(c));
        table.addView(header);
        for(int r=0;r<ROWS;r++){
            final int row=r; TableRow tr=new TableRow(this);
            TextView label=new TextView(this); label.setText(String.valueOf(r+1)); label.setGravity(Gravity.CENTER);
            label.setBackgroundColor(0xffe9edf5); label.setPadding(8,12,8,12); tr.addView(label);
            for(int c=0;c<COLS;c++){
                final int col=c; EditText e=new EditText(this); inputs[r][c]=e;
                e.setSingleLine(true); e.setTextSize(13); e.setMinWidth(dp(94)); e.setPadding(7,8,7,8);
                e.setBackgroundResource(android.R.drawable.edit_text);
                e.setText(cells[r][c]); e.setSelectAllOnFocus(true);
                e.setOnFocusChangeListener((v,focus)->{if(focus){selectedRow=row;selectedCol=col;status.setText("Cell "+colName(col)+(row+1)+" — prefix a formula with =");}});
                tr.addView(e);
            }
            table.addView(tr);
        }
    }
    private void addHeader(TableRow row,String s){TextView t=new TextView(this);t.setText(s);t.setGravity(Gravity.CENTER);t.setPadding(8,12,8,12);t.setBackgroundColor(0xffdce5f5);t.setTextColor(0xff17243a);t.setTypeface(null,1);row.addView(t);}
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private String colName(int c){String s="";for(c++;c>0;c=(c-1)/26)s=(char)('A'+(c-1)%26)+s;return s;}
    private void readGrid(){for(int r=0;r<ROWS;r++)for(int c=0;c<COLS;c++)cells[r][c]=inputs[r][c].getText().toString();}
    private void calculate(){
        for(int r=0;r<ROWS;r++)for(int c=0;c<COLS;c++){
            String x=cells[r][c].trim(); if(!x.startsWith("=")){values[r][c]=x;continue;}
            try{values[r][c]=format(eval(x.substring(1),r,c));}
            catch(Exception ex){values[r][c]="#ERROR";}
        }
    }
    private double eval(String expr,int r,int c){
        String x=expr.trim().toUpperCase(Locale.ROOT);
        if(x.startsWith("SUM(")&&x.endsWith(")"))return range(x.substring(4,x.length()-1),false);
        if(x.startsWith("AVERAGE(")&&x.endsWith(")"))return range(x.substring(8,x.length()-1),true);
        if(x.startsWith("MIN(")&&x.endsWith(")"))return rangeMinMax(x.substring(4,x.length()-1),true);
        if(x.startsWith("MAX(")&&x.endsWith(")"))return rangeMinMax(x.substring(4,x.length()-1),false);
        int op=findOperator(x);
        if(op>0){char ch=x.charAt(op);double a=eval(x.substring(0,op),r,c),b=eval(x.substring(op+1),r,c);
            switch(ch){case '+':return a+b;case '-':return a-b;case '*':return a*b;case '/':if(b==0)throw new ArithmeticException();return a/b;}}
        if(x.matches("[A-Z]+[1-9][0-9]*")){int[] p=cellRef(x);String v=values[p[0]][p[1]];return v.isEmpty()?0:Double.parseDouble(v);}
        return Double.parseDouble(x);
    }
    private int findOperator(String s){for(int i=s.length()-1;i>0;i--){char ch=s.charAt(i);if((ch=='+'||ch=='-')&&i>0)return i;if(ch=='*'||ch=='/')return i;}return -1;}
    private double range(String spec,boolean average){double sum=0;int n=0;for(double v:rangeValues(spec)){sum+=v;n++;}if(n==0)throw new IllegalArgumentException();return average?sum/n:sum;}
    private double rangeMinMax(String spec,boolean min){List<Double> a=rangeValues(spec);if(a.isEmpty())throw new IllegalArgumentException();double v=a.get(0);for(double d:a)v=min?Math.min(v,d):Math.max(v,d);return v;}
    private List<Double> rangeValues(String spec){String[] p=spec.split(":");if(p.length!=2)throw new IllegalArgumentException();int[] a=cellRef(p[0].trim()),b=cellRef(p[1].trim());List<Double> out=new ArrayList<>();for(int r=Math.min(a[0],b[0]);r<=Math.max(a[0],b[0]);r++)for(int c=Math.min(a[1],b[1]);c<=Math.max(a[1],b[1]);c++){String v=values[r][c];if(v!=null&&!v.isEmpty())try{out.add(Double.parseDouble(v));}catch(Exception ignored){}}return out;}
    private int[] cellRef(String s){int i=0,col=0;while(i<s.length()&&Character.isLetter(s.charAt(i))){col=col*26+(Character.toUpperCase(s.charAt(i))-'A'+1);i++;}int row=Integer.parseInt(s.substring(i))-1;if(row<0||row>=ROWS||col<1||col>COLS)throw new IllegalArgumentException();return new int[]{row,col-1};}
    private String format(double d){if(Double.isNaN(d)||Double.isInfinite(d))return "#ERROR";return Math.abs(d-Math.rint(d))<1e-10?String.valueOf((long)Math.rint(d)):String.format(Locale.US,"%.6f",d).replaceAll("0+$","").replaceAll("\\.$","");}
    private void renderValues(){StringBuilder summary=new StringBuilder();int formulas=0;for(int r=0;r<ROWS;r++)for(int c=0;c<COLS;c++){inputs[r][c].setHint("");if(cells[r][c].trim().startsWith("=")){formulas++;if(summary.length()<700)summary.append(colName(c)).append(r+1).append(" = ").append(values[r][c]).append("   ");}}status.setText(formulas==0?"No formulas in this sheet.":("Calculated "+formulas+" formula(s): "+summary.toString()));}
    private void addRow(){readGrid();status.setText("This sheet has 30 editable rows. Save as CSV to preserve cell values and formulas.");}
    private void open(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("text/*");startActivityForResult(i,OPEN);}
    private void save(){readGrid();Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("text/csv");i.putExtra(Intent.EXTRA_TITLE,"spreadsheet.csv");startActivityForResult(i,SAVE);}
    private void writeCsv(Uri uri){try(OutputStream out=getContentResolver().openOutputStream(uri,"w")){if(out==null)throw new Exception("Unable to open output");StringBuilder b=new StringBuilder();for(int r=0;r<ROWS;r++){int last=COLS-1;while(last>=0&&cells[r][last].isEmpty())last--;if(last<0)continue;for(int c=0;c<=last;c++){if(c>0)b.append(',');String v=cells[r][c];if(v.contains(",")||v.contains("\"")||v.contains("\n"))b.append('"').append(v.replace("\"","\"\"")).append('"');else b.append(v);}b.append("\r\n");}out.write(b.toString().getBytes(StandardCharsets.UTF_8));current=uri;Toast.makeText(this,"CSV saved.",Toast.LENGTH_SHORT).show();}catch(Exception e){error(e.getMessage());}}
    private void readCsv(Uri uri){try(BufferedReader br=new BufferedReader(new InputStreamReader(getContentResolver().openInputStream(uri),StandardCharsets.UTF_8))){for(int r=0;r<ROWS;r++)for(int c=0;c<COLS;c++)cells[r][c]="";String line;int r=0;while((line=br.readLine())!=null&&r<ROWS){List<String> row=parseCsv(line);for(int c=0;c<row.size()&&c<COLS;c++)cells[r][c]=row.get(c);r++;}buildGrid();calculate();renderValues();current=uri;status.setText("Loaded "+uri.getLastPathSegment());}catch(Exception e){error("Could not read CSV: "+e.getMessage());}}
    private List<String> parseCsv(String line){List<String> out=new ArrayList<>();StringBuilder s=new StringBuilder();boolean q=false;for(int i=0;i<line.length();i++){char ch=line.charAt(i);if(ch=='"'){if(q&&i+1<line.length()&&line.charAt(i+1)=='"'){s.append('"');i++;}else q=!q;}else if(ch==','&&!q){out.add(s.toString());s.setLength(0);}else s.append(ch);}out.add(s.toString());return out;}
    @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(res!=RESULT_OK||data==null||data.getData()==null)return;if(req==OPEN)readCsv(data.getData());if(req==SAVE){readGrid();calculate();writeCsv(data.getData());}}
    private void error(String m){new AlertDialog.Builder(this).setTitle("Spreadsheet").setMessage(m==null?"Operation failed":m).setPositiveButton("OK",null).show();}
}
