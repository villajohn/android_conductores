package co.edu.cu.cupconductores.utils


public class Constants {

    companion object {
        private val BASE_URL = "https://routes.cup.edu.co/mvrest/api/OASYS/mvRest/basic/call/ROUTETRACK/"
        private val SIMPLE_URL = "https://routes.cup.edu.co/mvrest/api/OASYS/mvRest/"
        private val AUTORIZE = "autorize"
        private val SETPOS = "setpos"
        private val LOGOUT = "Security/logout"

        fun urlLogin(): String {
            return BASE_URL
        }

        fun urlLogOut(): String {
            return SIMPLE_URL + LOGOUT
        }

        fun urlPosition(): String{
            return BASE_URL
        }

        fun urlAuthenticate(): String {
            return "https://routes.cup.edu.co/mvrest/api/OASYS/mvRest/security/authenticate"
        }
    }

}