package com.example



import com.example.database.DatabaseFactory
import com.password4j.Password
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.sql.SQLException
import kotlin.use

class UserDao {
    suspend fun getUsers(): List<User> =
        withContext(Dispatchers.IO) {

            val users = mutableListOf<User>()

            DatabaseFactory.getConnection().use { connection ->

                val statement = connection.prepareStatement(
                    "SELECT id, name, email, phone, passwordHash FROM users"
                )

                statement.use { query ->

                    val result = query.executeQuery()

                    result.use {
                        while (it.next()) {

                            users.add(
                                User(
                                    id = it.getInt("id"),
                                    name = it.getString("name"),
                                    email = it.getString("email"),
                                    phone = it.getString("phone"),
                                    passwordHash = it.getString("passwordHash")
                                )
                            )
                        }
                    }
                }
            }

            users
        }
    suspend fun getAdmins(): List<User> =
        withContext(Dispatchers.IO) {

            val users = mutableListOf<User>()

            DatabaseFactory.getConnection().use { connection ->

                val statement = connection.prepareStatement(
                    "SELECT id, name, email, phone, passwordHash FROM admins"
                )

                statement.use { query ->

                    val result = query.executeQuery()

                    result.use {
                        while (it.next()) {

                            users.add(
                                User(
                                    id = it.getInt("id"),
                                    name = it.getString("name"),
                                    email = it.getString("email"),
                                    phone = it.getString("phone"),
                                    passwordHash = it.getString("passwordHash")
                                )
                            )
                        }
                    }
                }
            }

            users
        }

    suspend fun getUser(id: Int): User? =
        withContext(Dispatchers.IO) {

            var user: User? = null

            DatabaseFactory.getConnection().use { connection ->

                val statement = connection.prepareStatement(
                    "SELECT id, name, email, phone, passwordHash FROM users WHERE id = $id"
                )

                statement.use { query ->

                    val result = query.executeQuery()

                    result.use {
                        while (it.next()) {
                            user = User(
                                id = it.getInt("id"),
                                name = it.getString("name"),
                                email = it.getString("email"),
                                phone = it.getString("phone"),
                                passwordHash = it.getString("passwordHash")
                            )
                        }

                    }
                }
            }
            user
        }
    suspend fun getAdmin(id: Int): User? =
        withContext(Dispatchers.IO) {

            var user: User? = null

            DatabaseFactory.getConnection().use { connection ->

                val statement = connection.prepareStatement(
                    "SELECT id, name, email, phone, passwordHash FROM admins WHERE id = $id"
                )

                statement.use { query ->

                    val result = query.executeQuery()

                    result.use {
                        while (it.next()) {
                            user = User(
                                id = it.getInt("id"),
                                name = it.getString("name"),
                                email = it.getString("email"),
                                phone = it.getString("phone"),
                                passwordHash = it.getString("passwordHash")
                            )
                        }

                    }
                }
            }
            user
        }
    suspend fun createUserLocation(id: Int, lat: Double, lon: Double) = withContext(Dispatchers.IO) {
        val sql = "INSERT INTO user_locations (userId, lat, lon) VALUES (?, ?, ?)"

        try {
            DatabaseFactory.getConnection().use { connection ->
                connection.prepareStatement(sql).use { statement ->
                    statement.setInt(1, id)
                    statement.setDouble(2, lat)
                    statement.setDouble(3, lon)
                    statement.executeUpdate()
                }
            }
        } catch (e: SQLException) {
            println("Error in createUserLocation: ${e.message}")
        }
    }

    suspend fun setUser(userResponse: UserResponse) = withContext(Dispatchers.IO) {
        val hash = Password.hash(userResponse.password).withArgon2().result
        val sql = "INSERT INTO users (name, email, phone, passwordHash) VALUES (?, ?, ?, ?)"

        try {
            DatabaseFactory.getConnection().use { connection ->
                connection.prepareStatement(sql).use { statement ->
                    statement.setString(1, userResponse.name)
                    statement.setString(2, userResponse.email)
                    statement.setString(3, userResponse.phone)
                    statement.setString(4, hash) //pass
                    statement.executeUpdate()
                }
            }
        } catch (e: SQLException) {
            println("Error in setUser: ${e.message}")
        }

    }
    suspend fun deleteUser(id: Int) = withContext(Dispatchers.IO) {

        val userSql = "DELETE FROM users WHERE id = ?"
        val requestSql = "DELETE FROM friend_requests WHERE userId = ? OR friendId = ?"
        val friendsSql = "DELETE FROM friends WHERE userId = ? OR friendId = ?"
        val locationSql = "DELETE FROM user_locations WHERE userId = ?"
        val reportSql = "DELETE FROM reports WHERE userId = ?"
        val contactSql = "DELETE FROM emergency_contacts WHERE user_id = ?"
        val nullForeigns = "UPDATE emergency_contacts SET trusted_id = NULL WHERE trusted_id = ?"


        DatabaseFactory.getConnection().use { connection ->
            connection.autoCommit = false
            try {
                //delete any friend Requests
                connection.prepareStatement(requestSql).use { statement ->
                    statement.setInt(1, id)
                    statement.setInt(2, id)
                    statement.executeUpdate()
                }
                //delete friends
                connection.prepareStatement(friendsSql).use { statement ->
                    statement.setInt(1, id)
                    statement.setInt(2, id)
                    statement.executeUpdate()
                }
                //delete location
                connection.prepareStatement(locationSql).use { statement ->
                    statement.setInt(1, id)
                    statement.executeUpdate()
                }
                //null the foreigns
                connection.prepareStatement(nullForeigns).use { statement ->
                    statement.setInt(1, id)
                    statement.executeUpdate()
                }
                //delete any of their contacts
                connection.prepareStatement(contactSql).use { statement ->
                    statement.setInt(1, id)
                    statement.executeUpdate()
                }
                //delete reports
                connection.prepareStatement(reportSql).use { statement ->
                    statement.setInt(1, id)
                    statement.executeUpdate()
                }
                //delete user
                connection.prepareStatement(userSql).use { statement ->
                    statement.setInt(1, id)
                    val rowsAffected = statement.executeUpdate()

                    connection.commit()
                }
            } catch (e: SQLException) {
                connection.rollback()
                println("Error in deletingUser: ${e.message}")
            }
            finally {
                connection.autoCommit = true
            }
        }
    }
        suspend fun setContact(contactResponse: ContactResponse) = withContext(Dispatchers.IO) {
            val sql = "INSERT INTO emergency_contacts (user_id, number, name, trusted_id) VALUES (?, ?, ?, ?)"

            try {
                DatabaseFactory.getConnection().use { connection ->
                    connection.prepareStatement(sql).use { statement ->
                        statement.setInt(1, contactResponse.user_id)
                        statement.setString(2, contactResponse.number)
                        statement.setString(3, contactResponse.name)
                        statement.setObject(4, contactResponse.trusted_id)
                        statement.executeUpdate()
                    }
                }
            } catch (e: SQLException) {
                println("Error in setContact: ${e.message}")
            }

        }

        suspend fun setReport(reportResponse: ReportResponse) = withContext(Dispatchers.IO) {
            val sql =
                "INSERT INTO reports ( date, subject, body, status, userId, lat, lon) VALUES (?, ?, ?, ?, ?, ?, ?)"

            try {
                DatabaseFactory.getConnection().use { connection ->
                    connection.prepareStatement(sql).use { statement ->
                        statement.setString(1, reportResponse.date)
                        statement.setString(2, reportResponse.subject)
                        statement.setString(3, reportResponse.body)
                        statement.setString(4, reportResponse.status)
                        statement.setInt(5, reportResponse.userId)
                        statement.setDouble(6, reportResponse.lat)
                        statement.setDouble(7, reportResponse.lon)

                        statement.executeUpdate()
                    }
                }
            } catch (e: SQLException) {
                println("Error in setReport: ${e.message}")
            }

        }

        //excludes password
        suspend fun updateUser(user: User) = withContext(Dispatchers.IO) {

            val sql = "UPDATE users SET name = ?, email = ?, phone = ? WHERE id = ${user.id}"

            try {
                DatabaseFactory.getConnection().use { connection ->
                    connection.prepareStatement(sql).use { statement ->
                        statement.setString(1, user.name)
                        statement.setString(2, user.email)
                        statement.setString(3, user.phone)
                        statement.executeUpdate()
                    }
                }
            } catch (e: SQLException) {
                println("Error in setUser: ${e.message}")
            }
        }

        suspend fun getReports(): List<Report> =
            withContext(Dispatchers.IO) {

                val reports = mutableListOf<Report>()

                DatabaseFactory.getConnection().use { connection ->

                    val statement = connection.prepareStatement(
                        "SELECT * FROM reports"
                    )

                    statement.use { query ->

                        val result = query.executeQuery()

                        result.use {
                            while (it.next()) {

                                reports.add(
                                    Report(
                                        id = it.getInt("id"),
                                        date = it.getString("date"),
                                        subject = it.getString("subject"),
                                        status = it.getString("status"),
                                        body = it.getString("body"),
                                        lat = it.getDouble("lat"),
                                        lon = it.getDouble("lon"),
                                        userId = it.getInt("userId"),
                                    )
                                )
                            }
                        }
                    }
                }

                reports
            }

        suspend fun setReportStatus(id: Int, status: String) = withContext(Dispatchers.IO) {

            val sql = "UPDATE reports SET status = ? WHERE id = $id"

            try {
                DatabaseFactory.getConnection().use { connection ->
                    connection.prepareStatement(sql).use { statement ->
                        statement.setString(1, status)
                        statement.executeUpdate()
                    }
                }
            } catch (e: SQLException) {
                println("Error in setReportStatus: ${e.message}")
            }
        }

        suspend fun getUserByPhone(phone: String): User? =
            withContext(Dispatchers.IO) {

                var user: User? = null

                DatabaseFactory.getConnection().use { connection ->

                    val statement = connection.prepareStatement(
                        "SELECT id, name, email, phone, passwordHash FROM users WHERE phone = $phone"
                    )

                    statement.use { query ->

                        val result = query.executeQuery()

                        result.use {
                            if (it.next()) {
                                user = User(
                                    id = it.getInt("id"),
                                    name = it.getString("name"),
                                    email = it.getString("email"),
                                    phone = it.getString("phone"),
                                    passwordHash = it.getString("passwordHash")
                                )
                            }

                        }
                    }
                }
                user
            }

        suspend fun getUserByName(name: String): User? =
            withContext(Dispatchers.IO) {

                var user: User? = null

                DatabaseFactory.getConnection().use { connection ->

                    val statement = connection.prepareStatement(
                        "SELECT id, name, email, phone, passwordHash FROM users WHERE name = $name"
                    )

                    statement.use { query ->

                        val result = query.executeQuery()

                        result.use {
                            if (it.next()) {
                                user = User(
                                    id = it.getInt("id"),
                                    name = it.getString("name"),
                                    email = it.getString("email"),
                                    phone = it.getString("phone"),
                                    passwordHash = it.getString("passwordHash")
                                )
                            }

                        }
                    }
                }
                user
            }

        suspend fun getAdminByName(name: String): User? =
            withContext(Dispatchers.IO) {

                var user: User? = null

                DatabaseFactory.getConnection().use { connection ->

                    val statement = connection.prepareStatement(
                        "SELECT id, name, email, phone, passwordHash FROM admins WHERE name = $name"
                    )

                    statement.use { query ->

                        val result = query.executeQuery()

                        result.use {
                            if (it.next()) {
                                user = User(
                                    id = it.getInt("id"),
                                    name = it.getString("name"),
                                    email = it.getString("email"),
                                    phone = it.getString("phone"),
                                    passwordHash = it.getString("passwordHash")
                                )
                            }

                        }
                    }
                }
                user
            }

        suspend fun getUserByEmail(email: String): User? =
            withContext(Dispatchers.IO) {

                var user: User? = null

                DatabaseFactory.getConnection().use { connection ->

                    val statement = connection.prepareStatement(
                        "SELECT id, name, email, phone, passwordHash FROM users WHERE email = $email"
                    )

                    statement.use { query ->

                        val result = query.executeQuery()

                        result.use {
                            if (it.next()) {
                                user = User(
                                    id = it.getInt("id"),
                                    name = it.getString("name"),
                                    email = it.getString("email"),
                                    phone = it.getString("phone"),
                                    passwordHash = it.getString("passwordHash")
                                )
                            }

                        }
                    }
                }
                user
            }

        suspend fun getUsersReports(id: Int): List<Report> =
            withContext(Dispatchers.IO) {

                val reports = mutableListOf<Report>()

                DatabaseFactory.getConnection().use { connection ->

                    val statement = connection.prepareStatement(
                        "SELECT * FROM reports WHERE userId = $id"
                    )

                    statement.use { query ->

                        val result = query.executeQuery()

                        result.use {
                            while (it.next()) {

                                reports.add(
                                    Report(
                                        id = it.getInt("id"),
                                        date = it.getString("date"),
                                        subject = it.getString("subject"),
                                        status = it.getString("status"),
                                        body = it.getString("body"),
                                        lat = it.getDouble("lat"),
                                        lon = it.getDouble("lon"),
                                        userId = it.getInt("userId"),
                                    )
                                )
                            }
                        }
                    }
                }

                reports
            }

        suspend fun getActiveReports(): List<Report> =
            withContext(Dispatchers.IO) {

                val reports = mutableListOf<Report>()

                DatabaseFactory.getConnection().use { connection ->

                    val statement = connection.prepareStatement(
                        "SELECT * FROM reports WHERE status = 'ACTIVE'"
                    )

                    statement.use { query ->

                        val result = query.executeQuery()

                        result.use {
                            while (it.next()) {

                                reports.add(
                                    Report(
                                        id = it.getInt("id"),
                                        date = it.getString("date"),
                                        subject = it.getString("subject"),
                                        status = it.getString("status"),
                                        body = it.getString("body"),
                                        lat = it.getDouble("lat"),
                                        lon = it.getDouble("lon"),
                                        userId = it.getInt("userId"),
                                    )
                                )
                            }
                        }
                    }

                }

                reports
            }

        suspend fun getUsersContacts(id: Int): List<Contact> =
            withContext(Dispatchers.IO) {

                val contacts = mutableListOf<Contact>()

                DatabaseFactory.getConnection().use { connection ->

                    val statement = connection.prepareStatement(
                        "SELECT * FROM emergency_contacts WHERE user_id = $id"
                    )

                    statement.use { query ->

                        val result = query.executeQuery()

                        result.use {
                            while (it.next()) {

                                contacts.add(
                                    Contact(
                                        entry_id = it.getInt("entry_id"),
                                        user_id = it.getInt("user_id"),
                                        number = it.getString("number"),
                                        name = it.getString("name"),
                                        trusted_id = it.getInt("trusted_id")
                                    )
                                )
                            }
                        }
                    }
                }

                contacts
            }
    suspend fun getUserLocation(id: Int): Location? =
        withContext(Dispatchers.IO) {

            var userLocation: Location? = null
            DatabaseFactory.getConnection().use { connection ->

                val statement = connection.prepareStatement(
                    "SELECT * FROM user_locations WHERE userId = $id"
                )

                statement.use { query ->

                    val result = query.executeQuery()

                    result.use {
                        if(result.next()){
                            userLocation = Location(
                                lat = result.getDouble("lat"),
                                lon = result.getDouble("lon")
                            )
                        }

                    }
                }
            }

            userLocation
        }
    suspend fun approveRequest(friendRequest: FriendRequest) = withContext(Dispatchers.IO) {
        val updateStatus = "UPDATE friend_requests SET status = ? WHERE userId = ? AND friendId = ?"
        val addFriend = "INSERT INTO friends(userId, friendId) VALUES(?, ?), (?, ?)"
        DatabaseFactory.getConnection().use { connection ->
            connection.autoCommit = false
            try {
                connection.prepareStatement(updateStatus).use { statement ->
                    statement.setString(1, "ACCEPTED")
                    statement.setInt(2, friendRequest.userId)
                    statement.setInt(3, friendRequest.friendId)
                    statement.executeUpdate()
                }
                connection.prepareStatement(addFriend).use { statement ->
                    statement.setInt(1, friendRequest.userId)
                    statement.setInt(2, friendRequest.friendId)
                    statement.setInt(3, friendRequest.friendId)
                    statement.setInt(4, friendRequest.userId)
                    statement.executeUpdate()
                }

                connection.commit()
            } catch (e: SQLException) {
                connection.rollback()
                println("Error in approveRequest: ${e.message}")
            }
            finally {
                connection.autoCommit = true
            }
        }
    }
        suspend fun declineRequest(friendRequest: FriendRequest) = withContext(Dispatchers.IO) {
            val updateStatus = "UPDATE friend_requests SET status = ? WHERE userId = ? AND friendId = ?"
            DatabaseFactory.getConnection().use { connection ->
                try {
                    connection.prepareStatement(updateStatus).use { statement ->
                        statement.setString(1, "DECLINED")
                        statement.setInt(2, friendRequest.userId)
                        statement.setInt(3, friendRequest.friendId)
                        statement.executeUpdate()
                    }
                } catch (e: SQLException) {
                    println("Error in declineRequest: ${e.message}")
                }
            }
        }
    suspend fun cancelRequest(friendRequest: FriendRequest) = withContext(Dispatchers.IO) {
        val sql = "DELETE FROM friend_requests WHERE userId = ? AND friendId = ?"
        DatabaseFactory.getConnection().use { connection ->
            try {
                connection.prepareStatement(sql).use { statement ->
                    statement.setInt(1, friendRequest.userId)
                    statement.setInt(2, friendRequest.friendId)
                    statement.executeUpdate()
                }
            } catch (e: SQLException) {
                println("Error in cancelRequest: ${e.message}")
            }
        }
    }
    suspend fun createRequest(friendRequest: FriendRequest) = withContext(Dispatchers.IO) {
        val sql = "INSERT INTO friend_requests(userId, friendId, status) VALUES(?, ?, ?)"
        DatabaseFactory.getConnection().use { connection ->
            try {
                connection.prepareStatement(sql).use { statement ->
                    statement.setInt(1, friendRequest.userId)
                    statement.setInt(2, friendRequest.friendId)
                    statement.setString(3, "PENDING")
                    statement.executeUpdate()
                }
            } catch (e: SQLException) {
                println("Error in createRequest: ${e.message}")
            }
        }
    }
    suspend fun getOutgoingRequests(id: Int): List<FriendRequest> =
        withContext(Dispatchers.IO) {

            val requests = mutableListOf<FriendRequest>()

            DatabaseFactory.getConnection().use { connection ->

                val statement = connection.prepareStatement(
                    "SELECT * FROM friend_requests WHERE friendId = $id AND status = 'PENDING'"
                )

                statement.use { query ->

                    val result = query.executeQuery()

                    result.use {
                        while (it.next()) {
                            requests.add(
                                FriendRequest(
                                    userId = it.getInt("userId"),
                                    friendId = it.getInt("friendId"),
                                    status = it.getString("status")
                                )
                            )
                        }
                    }
                }
            }

            requests
        }
    suspend fun getIncomingRequests(id: Int): List<FriendRequest> =
        withContext(Dispatchers.IO) {

            val requests = mutableListOf<FriendRequest>()

            DatabaseFactory.getConnection().use { connection ->

                val statement = connection.prepareStatement(
                    "SELECT * FROM friend_requests WHERE userId = $id AND status = 'PENDING'"
                )

                statement.use { query ->

                    val result = query.executeQuery()

                    result.use {
                        while (it.next()) {
                            requests.add(
                                FriendRequest(
                                    userId = it.getInt("userId"),
                                    friendId = it.getInt("friendId"),
                                    status = it.getString("status")
                                )
                            )
                        }
                    }
                }
            }

            requests
        }
    suspend fun getFriends(id: Int): List<User> =
        withContext(Dispatchers.IO) {

            val friends = mutableListOf<User>()

            DatabaseFactory.getConnection().use { connection ->

                val statement = connection.prepareStatement(
                    "SELECT * " +
                            "FROM users u " +
                            "JOIN friends f ON u.id = f.friendId " +
                            "WHERE f.userId = $id"
                )

                statement.use { query ->

                    val result = query.executeQuery()

                    result.use {
                        while (it.next()) {
                            friends.add(
                                User(
                                    id = it.getInt("id"),
                                    name = it.getString("name"),
                                    email = it.getString("email"),
                                    phone = it.getString("phone"),
                                    passwordHash = "NULL"
                                )
                            )
                        }
                    }
                }
            }

            friends
        }
    suspend fun updateLocation(id: Int, lat: Double, lon: Double) = withContext(Dispatchers.IO) {
        val updateStatus = "UPDATE user_locations SET lat = ?, lon = ? WHERE userId = ?"
        DatabaseFactory.getConnection().use { connection ->
            try {
                connection.prepareStatement(updateStatus).use { statement ->
                    statement.setDouble(1, lat)
                    statement.setDouble(2, lon)
                    statement.setInt(3, id)
                    statement.executeUpdate()
                }
            } catch (e: SQLException) {
                println("Error in setLocation: ${e.message}")
            }
        }
    }
    }






