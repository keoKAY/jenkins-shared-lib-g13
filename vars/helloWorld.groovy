import utils.docker.Constant;
// import utils.docker.*;  
def call(){
   sh """
    echo "${Constant.EMAIL_MESSAGE}"
    whoami 
    curl ifconfig.me 
    echo "Welcome to Shared Library " 
   """

}
