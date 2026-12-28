package app.stratalens.offline;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import android.app.*;
import android.content.*;
import android.os.*;
import org.json.JSONObject;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34)
public class UpdatesTest {
 @Test public void foregroundOnly() throws Exception {
  Context context=RuntimeEnvironment.getApplication();
  context.getSharedPreferences("updates",0).edit().putBoolean("auto",false).commit();
  org.robolectric.android.controller.ActivityController<Main> controller=Robolectric.buildActivity(Main.class).setup();
  Main a=controller.get(); Updates u=a.updates;
  assertTrue(u.visible);assertNull(u.thread);
  u.available=new JSONObject("{\"tag\":\"v0.3\",\"patch\":452979,\"notes\":\"Camera fixes\"}");
  u.offer(true);
  assertTrue(u.dialog.isShowing());
  assertEquals("Update",u.dialog.getButton(-1).getText().toString());
  if(u.wifi()==null){
   u.dialog.getButton(-1).performClick();
   Shadows.shadowOf(Looper.getMainLooper()).idle();
   assertEquals("Use data",u.dialog.getButton(-1).getText().toString());
   assertTrue(u.prefs.getBoolean("wifi",true));
  }
  u.dialog.getButton(-2).performClick();
  Shadows.shadowOf(Looper.getMainLooper()).idle();
  assertNull(u.thread);
  u.options();assertTrue(u.dialog.isShowing());
  controller.pause().stop();
  assertFalse(u.visible);assertFalse(u.dialog.isShowing());
  controller.destroy();
 }
}
