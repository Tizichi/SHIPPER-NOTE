package com.tizichi.shippernote

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.UUID
import kotlin.math.roundToInt

private val Black=Color(0xFF000000)
private val SurfaceDark=Color(0xFF111722)
private val Blue=Color(0xFF55A7FF)
private val White=Color(0xFFF5F7FF)
private val Muted=Color(0xFF9BA7B8)
private val Line=Color(0xFF303B4B)

data class MotherNote(val id:String,val title:String,val position:Int,val childCount:Int=0)
data class ChildNote(val id:String,val motherId:String,val title:String,val body:String,val position:Int)
data class Board(val id:String,val title:String,val body:String)
data class Customer(val id:String,val name:String,val phone:String,val address:String,val note:String,val extra:String)

private class AppDb(context:Context):SQLiteOpenHelper(context,"shipper_note.db",null,2) {
 override fun onCreate(db:SQLiteDatabase) {
  db.execSQL("CREATE TABLE mother_notes(id TEXT PRIMARY KEY,title TEXT NOT NULL,position INTEGER NOT NULL)")
  db.execSQL("CREATE TABLE child_notes(id TEXT PRIMARY KEY,mother_id TEXT NOT NULL,title TEXT NOT NULL,body TEXT NOT NULL,position INTEGER NOT NULL)")
  db.execSQL("CREATE TABLE boards(id TEXT PRIMARY KEY,title TEXT NOT NULL,body TEXT NOT NULL)")
  db.execSQL("CREATE TABLE customers(id TEXT PRIMARY KEY,name TEXT NOT NULL,phone TEXT,address TEXT,note TEXT,extra TEXT)")
  db.execSQL("CREATE TABLE settings(key TEXT PRIMARY KEY,value TEXT NOT NULL)")
 }
 override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int) {
  if(oldVersion<2){
   db.execSQL("CREATE TABLE mother_notes(id TEXT PRIMARY KEY,title TEXT NOT NULL,position INTEGER NOT NULL)")
   db.execSQL("CREATE TABLE child_notes(id TEXT PRIMARY KEY,mother_id TEXT NOT NULL,title TEXT NOT NULL,body TEXT NOT NULL,position INTEGER NOT NULL)")
   db.rawQuery("SELECT id,title,body,position FROM notes ORDER BY position",null).use{c->
    while(c.moveToNext()){
     val id=c.getString(0);val title=c.getString(1);val body=c.getString(2);val pos=c.getInt(3)
     val m=ContentValues().apply{put("id",id);put("title",title);put("position",pos)}
     db.insert("mother_notes",null,m)
     val child=ContentValues().apply{put("id",id+"-child-1");put("mother_id",id);put("title","Ghi chú 1");put("body",body);put("position",0)}
     db.insert("child_notes",null,child)
    }
   }
   db.execSQL("DROP TABLE notes")
  }
 }
 fun mothers()=readableDatabase.rawQuery("SELECT m.id,m.title,m.position,(SELECT COUNT(*) FROM child_notes c WHERE c.mother_id=m.id) FROM mother_notes m ORDER BY m.position",null).use{c->buildList{while(c.moveToNext())add(MotherNote(c.getString(0),c.getString(1),c.getInt(2),c.getInt(3)))}}
 fun saveMother(n:MotherNote){val v=ContentValues().apply{put("id",n.id);put("title",n.title);put("position",n.position)};writableDatabase.insertWithOnConflict("mother_notes",null,v,SQLiteDatabase.CONFLICT_REPLACE)}
 fun deleteMother(id:String){writableDatabase.delete("child_notes","mother_id=?",arrayOf(id));writableDatabase.delete("mother_notes","id=?",arrayOf(id))}
 fun reorderMothers(list:List<MotherNote>){writableDatabase.beginTransaction();try{list.forEachIndexed{i,n->saveMother(n.copy(position=i))};writableDatabase.setTransactionSuccessful()}finally{writableDatabase.endTransaction()}}
 fun children(motherId:String)=readableDatabase.rawQuery("SELECT id,mother_id,title,body,position FROM child_notes WHERE mother_id=? ORDER BY position",arrayOf(motherId)).use{c->buildList{while(c.moveToNext())add(ChildNote(c.getString(0),c.getString(1),c.getString(2),c.getString(3),c.getInt(4)))}}
 fun saveChild(n:ChildNote){val v=ContentValues().apply{put("id",n.id);put("mother_id",n.motherId);put("title",n.title);put("body",n.body);put("position",n.position)};writableDatabase.insertWithOnConflict("child_notes",null,v,SQLiteDatabase.CONFLICT_REPLACE)}
 fun deleteChild(id:String){writableDatabase.delete("child_notes","id=?",arrayOf(id))}

 fun boards()=readableDatabase.rawQuery("SELECT id,title,body FROM boards ORDER BY rowid DESC",null).use{c->buildList{while(c.moveToNext())add(Board(c.getString(0),c.getString(1),c.getString(2)))}}
 fun saveBoard(b:Board){val v=ContentValues().apply{put("id",b.id);put("title",b.title);put("body",b.body)};writableDatabase.insertWithOnConflict("boards",null,v,SQLiteDatabase.CONFLICT_REPLACE)}
 fun deleteBoard(id:String){writableDatabase.delete("boards","id=?",arrayOf(id))}
 fun customers()=readableDatabase.rawQuery("SELECT id,name,phone,address,note,extra FROM customers ORDER BY rowid DESC",null).use{c->buildList{while(c.moveToNext())add(Customer(c.getString(0),c.getString(1),c.getString(2),c.getString(3),c.getString(4),c.getString(5)))}}
 fun saveCustomer(x:Customer){val v=ContentValues().apply{put("id",x.id);put("name",x.name);put("phone",x.phone);put("address",x.address);put("note",x.note);put("extra",x.extra)};writableDatabase.insertWithOnConflict("customers",null,v,SQLiteDatabase.CONFLICT_REPLACE)}
 fun deleteCustomer(id:String){writableDatabase.delete("customers","id=?",arrayOf(id))}
 fun setting(k:String,d:String)=readableDatabase.rawQuery("SELECT value FROM settings WHERE key=?",arrayOf(k)).use{if(it.moveToFirst())it.getString(0)else d}
 fun setSetting(k:String,value:String){val v=ContentValues().apply{put("key",k);put("value",value)};writableDatabase.insertWithOnConflict("settings",null,v,SQLiteDatabase.CONFLICT_REPLACE)}
}

class MainActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  // Ask Android to use the panel's 90 Hz mode when the device/display allows it.
  window.attributes = window.attributes.apply { preferredRefreshRate = 90f }
  val db=AppDb(this)
  setContent{App(db)}
 }
}

@Composable private fun App(db:AppDb){
 var tab by remember{mutableIntStateOf(0)}
 var mothers by remember{mutableStateOf(db.mothers())}
 var boards by remember{mutableStateOf(db.boards())}
 var customers by remember{mutableStateOf(db.customers())}
 var frosted by remember{mutableStateOf(db.setting("frosted","true")=="true")}
 val refreshMothers={mothers=db.mothers()};val refreshBoards={boards=db.boards()};val refreshCustomers={customers=db.customers()}
 MaterialTheme(colorScheme=darkColorScheme(background=Black,surface=SurfaceDark,primary=Blue,onBackground=White,onSurface=White)){
  Scaffold(containerColor=Black,bottomBar={NavigationBar(containerColor=Color(0xFF090D13)){listOf("Ghi chú","Tiến độ","Thông tin","Cài đặt").forEachIndexed{i,s->NavigationBarItem(selected=tab==i,onClick={tab=i},icon={Text(listOf("✎","▤","⌕","⚙")[i],fontSize=19.sp)},label={Text(s,fontSize=10.sp)},colors=NavigationBarItemDefaults.colors(selectedIconColor=Blue,selectedTextColor=Blue,indicatorColor=Color(0xFF20334B),unselectedIconColor=Muted,unselectedTextColor=Muted))}}}){
   Column(Modifier.fillMaxSize().background(Black).padding(it).padding(horizontal=18.dp).padding(top=18.dp)){
    Text("SHIPPER NOTE",color=Blue,fontSize=12.sp,fontWeight=FontWeight.Bold,letterSpacing=2.sp);Spacer(Modifier.height(10.dp))
    when(tab){0->NotesPage(db,mothers,refreshMothers,frosted);1->ProgressPage(db,boards,refreshBoards,frosted);2->CustomersPage(db,customers,refreshCustomers,frosted);else->SettingsPage(frosted){frosted=it;db.setSetting("frosted",it.toString())}}
   }
  }
 }
}

@Composable private fun Heading(title:String,sub:String){Text(title,color=White,fontSize=27.sp,fontWeight=FontWeight.Bold);Text(sub,color=Muted,fontSize=13.sp);Spacer(Modifier.height(16.dp))}
@Composable private fun Panel(glass:Boolean,modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit){
 Column(modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if(glass)SurfaceDark else Color(0xFF080808)).border(1.dp,if(glass)Color(0xFF29384C)else Color(0xFF242424),RoundedCornerShape(18.dp)).padding(14.dp),content=content)
}
@Composable private fun Primary(text:String,onClick:()->Unit,modifier:Modifier=Modifier){Button(onClick,modifier,colors=ButtonDefaults.buttonColors(containerColor=Blue,contentColor=Color.Black),shape=RoundedCornerShape(12.dp)){Text(text,fontWeight=FontWeight.SemiBold)}}

@Composable private fun NotesPage(db:AppDb,mothers:List<MotherNote>,refresh:()->Unit,glass:Boolean){
 var motherId by remember{mutableStateOf<String?>(null)}
 var selectedChildId by remember{mutableStateOf<String?>(null)}
 var children by remember(motherId){mutableStateOf(if(motherId==null) emptyList() else db.children(motherId!!))}
 var creatingMother by remember{mutableStateOf(false)}
 var motherTitle by remember{mutableStateOf("")}
 var childTitle by remember{mutableStateOf("")}
 var childBody by remember{mutableStateOf("")}
 val keyboard=LocalSoftwareKeyboardController.current
 val focus=LocalFocusManager.current
 val currentMother=mothers.firstOrNull{it.id==motherId}
 fun reloadChildren(){if(motherId!=null)children=db.children(motherId!!)}
 fun openMother(m:MotherNote){motherId=m.id;children=db.children(m.id);selectedChildId=children.firstOrNull()?.id;val c=children.firstOrNull();childTitle=c?.title.orEmpty();childBody=c?.body.orEmpty()}
 fun saveCurrentChild(){val id=selectedChildId?:return;if(childTitle.isNotBlank()&&motherId!=null){val old=children.firstOrNull{it.id==id};db.saveChild(ChildNote(id,motherId!!,childTitle.trim(),childBody,old?.position?:0));reloadChildren()}}
 if(motherId==null){
  Heading("Ghi chú","Mỗi ghi chú mẹ chứa nhiều ghi chú con")
  if(creatingMother){
   Panel(glass){
    Text("Tạo ghi chú mẹ",color=Blue,fontWeight=FontWeight.Bold)
    OutlinedTextField(motherTitle,{motherTitle=it},Modifier.fillMaxWidth(),label={Text("Tên ghi chú mẹ")},singleLine=true)
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
     Primary("Tạo",{if(motherTitle.isNotBlank()){val id=UUID.randomUUID().toString();db.saveMother(MotherNote(id,motherTitle.trim(),mothers.size));db.saveChild(ChildNote(UUID.randomUUID().toString(),id,"Ghi chú 1","",0));refresh();motherId=id;children=db.children(id);selectedChildId=children.firstOrNull()?.id;childTitle=children.firstOrNull()?.title.orEmpty();childBody="";creatingMother=false;motherTitle=""}},Modifier.weight(1f))
     OutlinedButton({creatingMother=false;motherTitle=""},Modifier.weight(1f)){Text("Hủy")}
    }
   }
   Spacer(Modifier.height(10.dp))
  }else Primary("+ Tạo ghi chú mẹ",{creatingMother=true;motherTitle=""},Modifier.fillMaxWidth())
  Spacer(Modifier.height(12.dp))
  LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(bottom=18.dp)){
   items(mothers,key={it.id}){m->
    val count=db.children(m.id).size
    Panel(glass,Modifier.clickable{openMother(m)}){
     Row(verticalAlignment=Alignment.CenterVertically){
      Column(Modifier.weight(1f)){Text(m.title,color=White,fontWeight=FontWeight.SemiBold);Text("${m.childCount} ghi chú con",color=Muted,fontSize=12.sp)}
      Text("›",color=Blue,fontSize=26.sp)
     }
    }
   }
  }
 }else{
  Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth()){
   Text("‹ Ghi chú mẹ",color=Blue,modifier=Modifier.clickable{saveCurrentChild();motherId=null;selectedChildId=null;refresh()}.padding(end=12.dp))
   Column(Modifier.weight(1f)){Text(currentMother?.title?: "Ghi chú mẹ",color=White,fontWeight=FontWeight.Bold,fontSize=19.sp);Text("Chọn nhanh ghi chú con bên dưới",color=Muted,fontSize=11.sp)}
  }
  Spacer(Modifier.height(12.dp))
  Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
   children.forEach{c->
    FilterChip(selected=selectedChildId==c.id,onClick={saveCurrentChild();selectedChildId=c.id;childTitle=c.title;childBody=c.body},label={Text(c.title,maxLines=1)})
   }
   AssistChip(onClick={val id=UUID.randomUUID().toString();val title="Ghi chú ${children.size+1}";db.saveChild(ChildNote(id,motherId!!,title,"",children.size));reloadChildren();selectedChildId=id;childTitle=title;childBody=""},label={Text("+ Thêm")})
  }
  Spacer(Modifier.height(12.dp))
  val selected=children.firstOrNull{it.id==selectedChildId}
  if(selected!=null){
   Panel(glass){
    Row(verticalAlignment=Alignment.CenterVertically){
     Text("Đang mở",color=Muted,fontSize=12.sp,modifier=Modifier.weight(1f))
     Text("Xóa ghi chú con",color=Color(0xFFFF7777),fontSize=12.sp,modifier=Modifier.clickable{db.deleteChild(selected.id);reloadChildren();val next=children.firstOrNull();selectedChildId=next?.id;childTitle=next?.title.orEmpty();childBody=next?.body.orEmpty()})
    }
    OutlinedTextField(childTitle,{childTitle=it},Modifier.fillMaxWidth(),label={Text("Tên ghi chú con")},singleLine=true)
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(childBody,{childBody=it},Modifier.fillMaxWidth().heightIn(min=250.dp),label={Text("Nội dung")},placeholder={Text("Viết ghi chú tại đây...")},minLines=8)
    Spacer(Modifier.height(8.dp))
    Primary("Lưu ghi chú",{saveCurrentChild();keyboard?.hide();focus.clearFocus()},Modifier.fillMaxWidth())
   }
  }else Panel(glass){Text("Chưa có ghi chú con. Nhấn + Thêm để tạo.",color=Muted)}
 }
}
@Composable private fun ProgressPage(db:AppDb,boards:List<Board>,refresh:()->Unit,glass:Boolean){
 var edit by remember{mutableStateOf<String?>(null)};var title by remember{mutableStateOf("")};var body by remember{mutableStateOf("")}
 Heading("Tiến độ","Mỗi bảng tiến độ là một trang riêng")
 if(edit!=null){Panel(glass){
  OutlinedTextField(title,{title=it},Modifier.fillMaxWidth(),label={Text("Tên trang")},singleLine=true)
  OutlinedTextField(body,{body=it},Modifier.fillMaxWidth().heightIn(min=160.dp),label={Text("Nội dung tiến độ")},minLines=5)
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Primary("Lưu",{if(title.isNotBlank()){db.saveBoard(Board(if(edit=="new")UUID.randomUUID().toString() else edit!!,title.trim(),body));refresh();edit=null}},Modifier.weight(1f));OutlinedButton({edit=null},Modifier.weight(1f)){Text("Hủy")}}
 };Spacer(Modifier.height(10.dp))}
 else Primary("+ Tạo trang tiến độ",{edit="new";title="";body=""},Modifier.fillMaxWidth())
 Spacer(Modifier.height(10.dp))
 LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(bottom=18.dp)){items(boards,key={it.id}){b->Panel(glass){Row(verticalAlignment=Alignment.CenterVertically){
  Column(Modifier.weight(1f).clickable{edit=b.id;title=b.title;body=b.body}){Text(b.title,color=White,fontWeight=FontWeight.Bold);Text(b.body.ifBlank{"Chưa có nội dung"},color=Muted,fontSize=12.sp,maxLines=2)}
  Text("Sửa",color=Blue,modifier=Modifier.clickable{edit=b.id;title=b.title;body=b.body}.padding(8.dp));Text("×",color=Muted,modifier=Modifier.clickable{db.deleteBoard(b.id);refresh()}.padding(8.dp))
 }}}}
}

@Composable private fun CustomersPage(db:AppDb,customers:List<Customer>,refresh:()->Unit,glass:Boolean){
 var search by remember{mutableStateOf("")};var form by remember{mutableStateOf(false)};var selected by remember{mutableStateOf<String?>(null)}
 var name by remember{mutableStateOf("")};var phone by remember{mutableStateOf("")};var address by remember{mutableStateOf("")};var note by remember{mutableStateOf("")};var extra by remember{mutableStateOf("")}
 val focus=LocalFocusManager.current
 val saveCustomer={if(name.isNotBlank()){db.saveCustomer(Customer(UUID.randomUUID().toString(),name.trim(),phone.trim(),address.trim(),note.trim(),extra.trim()));refresh();form=false;focus.clearFocus()}}
 Heading("Thông tin khách","Thông tin hỗ trợ cho ghi chú giao hàng")
 OutlinedTextField(search,{search=it},Modifier.fillMaxWidth(),singleLine=true,placeholder={Text("Tìm tên khách hàng...")},trailingIcon={if(search.isNotEmpty())Text("×",Modifier.clickable{search=""}.padding(8.dp),color=White)})
 Spacer(Modifier.height(10.dp))
 if(!form)Primary("+ Thêm khách hàng",{form=true;name="";phone="";address="";note="";extra=""},Modifier.fillMaxWidth())
 if(form){Spacer(Modifier.height(8.dp));Panel(glass){
  Text("Khách hàng mới",color=Blue,fontWeight=FontWeight.Bold)
  OutlinedTextField(name,{name=it},Modifier.fillMaxWidth(),label={Text("Tên khách hàng *")},singleLine=true,keyboardOptions=KeyboardOptions(imeAction=ImeAction.Next),keyboardActions=KeyboardActions(onNext={focus.moveFocus(androidx.compose.ui.focus.FocusDirection.Down)}))
  OutlinedTextField(phone,{phone=it},Modifier.fillMaxWidth(),label={Text("Số điện thoại")},singleLine=true,keyboardOptions=KeyboardOptions(imeAction=ImeAction.Next),keyboardActions=KeyboardActions(onNext={focus.moveFocus(androidx.compose.ui.focus.FocusDirection.Down)}))
  OutlinedTextField(address,{address=it},Modifier.fillMaxWidth(),label={Text("Địa chỉ")},keyboardOptions=KeyboardOptions(imeAction=ImeAction.Next),keyboardActions=KeyboardActions(onNext={focus.moveFocus(androidx.compose.ui.focus.FocusDirection.Down)}))
  OutlinedTextField(note,{note=it},Modifier.fillMaxWidth(),label={Text("Ghi chú")},keyboardOptions=KeyboardOptions(imeAction=ImeAction.Next),keyboardActions=KeyboardActions(onNext={focus.moveFocus(androidx.compose.ui.focus.FocusDirection.Down)}))
  OutlinedTextField(extra,{extra=it},Modifier.fillMaxWidth(),label={Text("Thông tin thêm")},keyboardOptions=KeyboardOptions(imeAction=ImeAction.Done),keyboardActions=KeyboardActions(onDone={saveCustomer()}))
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Primary("Lưu khách",{saveCustomer()},Modifier.weight(1f));OutlinedButton({form=false},Modifier.weight(1f)){Text("Hủy")}}
 }}
 Spacer(Modifier.height(10.dp))
 val filtered=customers.filter{it.name.contains(search,true)||it.phone.contains(search,true)||it.address.contains(search,true)}
 LazyColumn(contentPadding=PaddingValues(bottom=18.dp)){items(filtered,key={it.id}){c->
  Box{
   Row(Modifier.fillMaxWidth().clickable{selected=if(selected==c.id)null else c.id}.padding(horizontal=8.dp,vertical=14.dp),verticalAlignment=Alignment.CenterVertically){
    Column(Modifier.weight(1f)){Text(c.name,color=White,fontWeight=FontWeight.Medium);if(c.phone.isNotBlank())Text(c.phone,color=Muted,fontSize=12.sp)}
    Text("›",color=Blue,fontSize=23.sp)
   }
   HorizontalDivider(color=Line,thickness=0.7.dp,modifier=Modifier.align(Alignment.BottomCenter))
   DropdownMenu(expanded=selected==c.id,onDismissRequest={selected=null},modifier=Modifier.background(SurfaceDark).widthIn(min=220.dp,max=300.dp)){
    Text(c.name,color=Blue,fontWeight=FontWeight.Bold,modifier=Modifier.padding(horizontal=16.dp,vertical=8.dp))
    if(c.phone.isNotBlank())DropdownMenuItem(text={Text("SĐT: "+c.phone)},onClick={})
    if(c.address.isNotBlank())DropdownMenuItem(text={Text("Địa chỉ: "+c.address)},onClick={})
    if(c.note.isNotBlank())DropdownMenuItem(text={Text("Ghi chú: "+c.note)},onClick={})
    if(c.extra.isNotBlank())DropdownMenuItem(text={Text("Thêm: "+c.extra)},onClick={})
    DropdownMenuItem(text={Text("Xóa khách",color=Color(0xFFFF7777))},onClick={db.deleteCustomer(c.id);refresh();selected=null})
   }
  }
 }}
}

@Composable private fun SettingsPage(glass:Boolean,onChange:(Boolean)->Unit){
 Heading("Cài đặt","Tùy chỉnh trải nghiệm sử dụng")
 Panel(glass){Row(verticalAlignment=Alignment.CenterVertically){
  Column(Modifier.weight(1f)){Text("Kính mờ Liquid Glass",color=White,fontWeight=FontWeight.SemiBold);Text("Áp dụng trên các bề mặt trong ứng dụng",color=Muted,fontSize=12.sp)}
  Switch(checked=glass,onCheckedChange=onChange)
 }}
 Spacer(Modifier.height(12.dp))
 Panel(glass){Text("SHIPPER NOTE",color=Blue,fontWeight=FontWeight.Bold);Spacer(Modifier.height(4.dp));Text("Phiên bản 2.0 • Lưu dữ liệu ngoại tuyến",color=Muted,fontSize=12.sp);Text("Dữ liệu được lưu trực tiếp trên thiết bị.",color=Muted,fontSize=12.sp)}
}
