START_TIME=$( date '+%F_%H:%M:%S' )
# Retrieve Password
password=
if [ -z "$password" ]; then
  echo ''
  echo "Error: Database user credentials were not found and the database cannot be initialized."  
  exit 1;
fi

# Navigate to SQL directory and Run Initialization
touch $CB_STATE_DIR/logs/$CURRENT_TIME-sql-setup.log
(cd $CB_ROOT_DIR/sql || exit ;  ./configure-adb.sh $location $password $CONNSERVICE > $CB_STATE_DIR/logs/$CURRENT_TIME-sql-setup.log)
echo "DONE"

# FINISH TIME
FINISH_TIME=$( date '+%F_%H:%M:%S' )