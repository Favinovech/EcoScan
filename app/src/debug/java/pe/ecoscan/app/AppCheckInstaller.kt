package pe.ecoscan.app

import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

// Build de debug: usa el proveedor de depuración, que imprime un token en Logcat y debe
// registrarse en la consola de Firebase para que las llamadas a Gemini no se rechacen.
object AppCheckInstaller {
    fun install() {
        Firebase.appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
    }
}
