package com.example

import com.example.database.DatabaseFactory
import com.password4j.Password
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.*
import io.ktor.server.request.receive
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.String
import kotlin.use

fun Application.configureRouting() {
    val userDao = UserDao()
    routing {
        get("/") {
            call.respondText("Hello, World!")
        }
        get("/json/kotlinx-serialization") {
            call.respond(mapOf("hello" to "world"))
        }

            get("/users"){
                val name = call.request.queryParameters["name"]
                val email = call.request.queryParameters["email"]
                val phone = call.request.queryParameters["phone"]
                if(name != null){
                    val user = userDao.getUserByName(name)
                    if(user != null){
                        call.respond(user)
                    }
                    else{
                        call.respond("User not found!")
                    }
                }
                if(email != null){
                    val user = userDao.getUserByEmail(email)
                    if(user != null){
                        call.respond(user)
                    }
                    else{
                        call.respond("User not found!")
                    }
                }
                if(phone != null){
                    val user = userDao.getUserByPhone(phone)
                    if(user != null){
                        call.respond(user)
                    }
                    else{
                        call.respond("User not found!")
                    }
                }
                else{
                    val users = userDao.getUsers()
                    call.respond(users)
                }

            }
        post("/{id}/location"){
            val id = call.parameters["id"]!!.toInt()
            val lat = call.request.queryParameters["lat"]!!.toDouble()
            val lon = call.request.queryParameters["lon"]!!.toDouble()
            val initial = call.request.queryParameters["initial"]!!.toBooleanStrict()

            if(initial){
                userDao.createUserLocation(id, lat, lon)
                call.respond("Location created for $id : $lat, $lon")
            }else{
                userDao.updateLocation(id, lat, lon)
                call.respond("Location set for $id : $lat, $lon")
            }
        }
        get("/location/{id}"){
            val id = call.parameters["id"]!!.toInt()
            val location = userDao.getUserLocation(id)
            call.respond(location as Any) //?
        }
        get("/friends/get/{id}"){
            val userId = call.parameters["id"]!!.toInt()
            val direction = call.request.queryParameters["direction"]

            when (direction) {
                "outgoing" -> {
                    call.respond(userDao.getOutgoingRequests(userId))
                }
                "incoming" -> {
                    call.respond(userDao.getIncomingRequests(userId))
                }
                else -> {
                    call.respond(userDao.getFriends(userId))
                }
            }
        }
        post("/requests/{userId}/{friendId}"){
            val userId = call.parameters["userId"]!!.toInt()
            val friendId = call.parameters["friendId"]!!.toInt()
            val approve = call.request.queryParameters["approve"]?.toBooleanStrictOrNull()
            val cancel = call.request.queryParameters["cancel"]?.toBooleanStrictOrNull()
            if(approve != null && approve){
                userDao.approveRequest(FriendRequest(userId = userId, friendId = friendId))
                call.respond(message = "successful request approved")
            }
            else if(approve != null){
                userDao.declineRequest(FriendRequest(userId = userId, friendId = friendId))
                call.respond(message = "successful request declined")
            }
            else if(cancel != null && cancel){
                userDao.cancelRequest(FriendRequest(userId = userId, friendId = friendId))
                call.respond(message = "successful request canceled")
            }
            else{
                userDao.createRequest(FriendRequest(userId = userId, friendId = friendId))
                call.respond(message = "successful request created")
            }

        }
        get("/admins"){
            val name = call.request.queryParameters["name"]
            //val email = call.request.queryParameters["email"]
            //val phone = call.request.queryParameters["phone"]
            if(name != null){
                val user = userDao.getAdminByName(name)
                if(user != null){
                    call.respond(user)
                }
                else{
                    call.respond("User not found!")
                }
            }
//            if(email != null){
//                val user = userDao.getUserByEmail(email)
//                if(user != null){
//                    call.respond(user)
//                }
//                else{
//                    call.respond("User not found!")
//                }
//            }
//            if(phone != null){
//                val user = userDao.getUserByPhone(phone)
//                if(user != null){
//                    call.respond(user)
//                }
//                else{
//                    call.respond("User not found!")
//                }
//            }
            else{

                val users = userDao.getAdmins()
                call.respond(users)
            }

        }
        post("/users/{id}/delete"){
            val id = call.parameters["id"]!!.toInt()
            try{
                userDao.deleteUser(id)
            }
            catch(e: Exception){
                call.respond("User deletion failed!")
            }

        }
        post("/users") {
            try {
                val userResponse = call.receive<UserResponse>()

                println("Received user: $userResponse")

                val user = UserResponse(
                    name = userResponse.name,
                    email = userResponse.email,
                    phone = userResponse.phone,
                    password = userResponse.password,
                )

                userDao.setUser(user)

                call.respond(
                    status = HttpStatusCode.Created,
                    message = userResponse
                )
            } catch (e: Exception) {
                e.printStackTrace()

                call.respond(
                    status = HttpStatusCode.BadRequest,
                    message = mapOf(
                        "error" to (e.message ?: "Unknown error")
                    )
                )
            }
        }
        post("/users/update") {
            try {
                val user = call.receive<User>()

                println("Received user: $user")
                userDao.updateUser(user)

                call.respond(
                    status = HttpStatusCode.Created,
                    message = user
                )
            } catch (e: Exception) {
                e.printStackTrace()

                call.respond(
                    status = HttpStatusCode.BadRequest,
                    message = mapOf(
                        "error" to (e.message ?: "Unknown error")
                    )
                )
            }
        }
        post("/users/contact"){
            try{
                val contact = call.receive<ContactResponse>()

                println("Received contact: $contact")
                userDao.setContact(contact)

                call.respond(
                    status = HttpStatusCode.Created,
                    message = contact
                )
            }catch(e: Exception){
                e.printStackTrace()

                call.respond(
                    status = HttpStatusCode.BadRequest,
                    message = mapOf(
                        "error" to (e.message ?: "Unknown error")
                    )
                )
            }
        }

        post("/users/report"){
            try{
                val report = call.receive<ReportResponse>()

                println("Received report: $report")
                userDao.setReport(report)

                call.respond(
                    status = HttpStatusCode.Created,
                    message = report
                )
            }catch(e: Exception){
                e.printStackTrace()

                call.respond(
                    status = HttpStatusCode.BadRequest,
                    message = mapOf(
                        "error" to (e.message ?: "Unknown error")
                    )
                )
            }
        }
        get("/users/{id}"){
            val user = userDao.getUser(call.parameters["id"]!!.toInt())
            if (user != null){
                call.respond(user)
            }
            else{
                call.respond("User not found!")
            }
        }

        post("/users/pass"){
            try{

                val request = call.receive<LoginRequest>()
                println("Received request: $request")
                val user = userDao.getUser(request.id)
                if(user != null){
                    val isValid = Password.check(request.password, user.passwordHash).withArgon2()
                    println("Is password alike?: $isValid")
                    call.respond(message = isValid)
                }
                else{
                    call.respond("User not found!")
                }
            }catch(e: Exception){
                e.printStackTrace()

                call.respond(
                    status = HttpStatusCode.BadRequest,
                    message = mapOf(
                        "error" to (e.message ?: "Unknown error")
                    )
                )
            }
        }
        post("/admins/pass"){
            try{
                val request = call.receive<LoginRequest>()
                println("Received request: $request")
                val user = userDao.getAdmin(request.id) //needs to be get admin
                if(user != null){
                    val isValid = Password.check(request.password, user.passwordHash).withArgon2()
                    println("Is password alike?: $isValid")
                    call.respond(message = isValid)
                }
                else{
                    call.respond("User not found!")
                }
            }catch(e: Exception){
                e.printStackTrace()

                call.respond(
                    status = HttpStatusCode.BadRequest,
                    message = mapOf(
                        "error" to (e.message ?: "Unknown error")
                    )
                )
            }
        }
        get("/reports/status"){
            val activeReports: List<Report> = userDao.getActiveReports()
            call.respond(activeReports)
        }
        post("/reports/{id}/status"){
            val id = call.parameters["id"]!!.toInt()

            try{
                val status = call.receive<String>()
                println("Received status: $status")
                userDao.setReportStatus(id = id, status = status)
            }catch(e: Exception){
                call.respond(
                    status = HttpStatusCode.BadRequest,
                    message = mapOf(
                        "error" to (e.message ?: "Unknown error")
                    )
                )
            }
        }
        get("/reports/{id}"){
            val id = call.parameters["id"]!!.toInt()
            val userReports = userDao.getUsersReports(id)
            call.respond(userReports)
        }
        get("/reports/{id}"){
            val id = call.parameters["id"]!!.toInt()
            val userReports = userDao.getUsersReports(id)
            call.respond(userReports)
        }

        get("/reports"){
            val reports = userDao.getReports()
            call.respond(reports)
        }
        get("/contacts/{id}"){
            val id = call.parameters["id"]!!.toInt()
            val userContacts = userDao.getUsersContacts(id) // works, but should be user contacts
            call.respond(userContacts)
        }

    }
}

