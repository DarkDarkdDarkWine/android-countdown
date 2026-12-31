# 倒数日 1.0.1

这是一个本地倒数日应用，包名为 `cn.local.daysnote`，适用于 Android 9 及以上。应用没有联网权限。源码和安装包均不含用户的事件记录。

## 使用

- 点右上角加号新建，点任意日子编辑。日期支持公历和农历切换。生日选择每年重复，闰日或农历三十遇到不存在该日的年份会顺延至下一个有该日的年份。
- 点「小组件」预览 4 × 2 的近期日子，默认按日期显示最近三条。也可以打开「仅显示标星的日子」。添加到桌面需要留出相应空间。
- 记录只保存在手机上。卸载或清除应用数据之前，请在列表底部点「本地备份」导出 JSON。重新安装后可从相同入口导入。文件能直接阅读，请妥善保管。

## 源码构建

随附的 `build.sh` 负责编译、对齐和签名，应用未使用第三方运行库。构建环境为 macOS、JDK 17、Android SDK Platform 35 与 Build Tools 37.0.0，脚本使用系统的 `openssl`、`zip` 和 `shasum`。设置 `JAVA_HOME` 和 `ANDROID_SDK_ROOT` 后，在项目根目录执行以下命令。项目的上级目录需要可写。

~~~sh
mkdir -p ../.daysnote-build/tools/jdk/Contents
mkdir -m 700 -p ../.daysnote-build/keys
ln -s "$JAVA_HOME" ../.daysnote-build/tools/jdk/Contents/Home
ln -s "$ANDROID_SDK_ROOT/build-tools/37.0.0" ../.daysnote-build/tools/android-37.0
ln -s "$ANDROID_SDK_ROOT/platforms/android-35/android.jar" ../.daysnote-build/tools/android.jar
~~~

首次构建时用 `bash build.sh --init-key` 生成自己的签名，再运行 `bash build.sh`，产物是 `../.daysnote-build/倒数日.apk`。仓库不含签名密钥。请妥善保管 `../.daysnote-build/keys` 下的文件，覆盖安装需要沿用原签名。
