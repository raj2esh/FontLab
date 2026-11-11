package app.fontlab
import android.app.Application
import app.fontlab.ui.Container
class FontLabApp : Application() { lateinit var container: Container; override fun onCreate() { super.onCreate(); container = Container(this) } }
