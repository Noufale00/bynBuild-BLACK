#!/usr/bin/env sh
DEFAULT_JVM_OPTS='"-Xmx2048m"'
APP_NAME="Gradle"
APP_BASE_NAME=`basename "$0"`
MAX_FD="maximum"
warn () { echo "$*"; }
die () { echo "$*"; exit 1; }
case "`uname`" in
  CYGWIN* ) cygwin=true ;;
  Darwin* ) darwin=true ;;
  MINGW* ) mingw=true ;;
  MSYS_NT* ) msys=true ;;
esac
CLASSPATH=$APP_HOME/gradle/wrapper/gradle-wrapper.jar
if [ -x "$JAVA_HOME/bin/java" ] ; then
  JAVACMD="$JAVA_HOME/bin/java"
else
  JAVACMD="java"
fi
if ! command -v "$JAVACMD" >/dev/null 2>&1 ; then
  die "ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH."
fi
exec "$JAVACMD" $DEFAULT_JVM_OPTS -classpath "$CLASSPATH" org.gradle.wrapper.GradleWrapperMain "$@"
