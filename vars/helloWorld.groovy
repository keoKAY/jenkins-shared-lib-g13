import utils.docker.Constant; 
def call(){
   sh """
    echo "${Constant.EMAIL_MESSAGE}"
    whoami 
    curl ifconfig.me 
    echo "Welcome to Shared Library " 
   """

}
