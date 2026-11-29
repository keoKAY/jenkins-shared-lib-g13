def call(){
   sh """
    whoami 
    curl ifconfig.me 
    echo "Welcome to Shared Library " 
   """
}
