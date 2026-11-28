SDK_ROOT = C:/android_sdk
PLATFORM_JAR = $(SDK_ROOT)/platforms/android-21/android.jar
BUILD_TOOLS = $(SDK_ROOT)/build-tools/21.1.2

# Tools
JAVAC = javac
java7 = C:/Users/VukiYT2011/AppData/Local/Programs/Eclipse\ Adoptium/jdk-8.0.482.8-hotspot/bin/
DX = $(BUILD_TOOLS)/dx.bat
# File that makes it work on java7 (it just edits the java.exe)
DXEVIL = $(BUILD_TOOLS)/dxjava7.bat
AAPT = $(BUILD_TOOLS)/aapt.exe
APKSIGNER = $(BUILD_TOOLS)/apksigner.bat

# Project Paths
GEN_DIR = android/gen
OBJ_DIR = android/obj
BIN_DIR = bin
BIN2_DIR = android/bin
LIBS_DIR = android/libs

# Library JARs
CLASSPATH = "obj"

all: clean setup build_res compile_java dex_and_package sign alignnew
windows:
	C:\\Windows\\Microsoft.NET\\Framework64\\v4.0.30319\\csc.exe -r:InTheHand.Net.Bluetooth.dll -r:NAudio.dll -target:winexe -out:bin\\CatBT.exe src\\main.cs src\\desktoponly\\*.cs src\\tp\\*.cs
setup:
	mkdir -p $(GEN_DIR) $(OBJ_DIR) $(BIN_DIR) $(BIN2_DIR)
clean:
	rm -rf $(GEN_DIR) $(OBJ_DIR) $(BIN2_DIR)
build_res:
	$(AAPT) package -f -m \
		-J $(GEN_DIR) \
		-M android/AndroidManifest.xml \
		-S android/res \
		-I $(PLATFORM_JAR) \
		-F android/bin/resources.apk
		
compile_java:
	/usr/bin/find android/src -name "*.java" > android/java_files.txt	
	$(java7)javac -source 1.7 -target 1.7 -Xmaxerrs 1000 \
		-bootclasspath $(PLATFORM_JAR) \
		-d android/obj \
		-cp $(CLASSPATH) \
		android/gen/com/vukidev/catbt/R.java \
		@android/java_files.txt \
		-Xlint:-options
		

dex_and_package:
	$(AAPT) package -f -M android/AndroidManifest.xml -S android/res -A android/assets -I $(PLATFORM_JAR) -F android\\bin\\app-unsigned.apk
	$(BUILD_TOOLS)/dxjava7.bat --dex --output=android/bin/classes.dex android/obj || true
	cd $(BIN2_DIR) && jar -uf app-unsigned.apk classes.dex
	
sign:
	jarsigner -verbose -sigalg SHA1withRSA -digestalg SHA1 -keystore k.keystore -storepass android -keypass android android/bin/app-unsigned.apk nameofalias
	cp "android/bin/app-unsigned.apk" "android/bin/app-signed.apk"
	
alignnew:
	cp android/bin/app-signed.apk ./bin/app.apk

generatekey:
	keytool -genkey -v -keystore k.keystore -alias nameofalias -keyalg RSA -keysize 2048 -validity 10000 -storepass android -keypass android -dname "CN=VukiDev,O=VukiDev,C=US"
