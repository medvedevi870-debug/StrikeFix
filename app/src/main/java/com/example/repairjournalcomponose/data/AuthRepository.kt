package com.example.repairjournalcomponose.data

class AuthRepository(private val userDao: UserDao) {

    suspend fun ensureDemoAccounts() {
        if (userDao.findByEmail(DEMO_EMPLOYEE_EMAIL) == null) {
            runCatching {
                userDao.insert(
                    UserAccount(
                        name = "Алексей Смирнов",
                        email = DEMO_EMPLOYEE_EMAIL,
                        passwordHash = hashPassword(DEMO_PASSWORD),
                        role = UserRole.EMPLOYEE.name,
                        department = "Учебный корпус, каб. 204"
                    )
                )
            }
        }
        if (userDao.findByEmail(DEMO_TECH_EMAIL) == null) {
            runCatching {
                userDao.insert(
                    UserAccount(
                        name = "Дмитрий Волков",
                        email = DEMO_TECH_EMAIL,
                        passwordHash = hashPassword(DEMO_PASSWORD),
                        role = UserRole.TECHNICIAN.name,
                        department = "ИТ и тех. поддержка"
                    )
                )
            }
        }
    }

    suspend fun login(email: String, password: String): Result<UserAccount> {
        val cleanEmail = email.trim()
        val user = userDao.findByEmail(cleanEmail)
            ?: return Result.failure(IllegalArgumentException("Пользователь с таким email не найден"))
        if (user.passwordHash != hashPassword(password)) {
            return Result.failure(IllegalArgumentException("Неверный пароль"))
        }
        return Result.success(user)
    }

    suspend fun register(
        name: String,
        email: String,
        password: String,
        role: UserRole,
        department: String
    ): Result<UserAccount> {
        val cleanEmail = email.trim()
        val cleanName = name.trim()
        if (userDao.findByEmail(cleanEmail) != null) {
            return Result.failure(IllegalArgumentException("Аккаунт с таким email уже существует"))
        }
        val newUser = UserAccount(
            name = cleanName,
            email = cleanEmail,
            passwordHash = hashPassword(password),
            role = role.name,
            department = department.trim()
        )
        val newId = userDao.insert(newUser)
        return Result.success(newUser.copy(id = newId))
    }

    suspend fun getUserById(id: Long): UserAccount? = userDao.findById(id)

    suspend fun getDemoAccount(role: UserRole): UserAccount? {
        ensureDemoAccounts()
        val email = if (role == UserRole.TECHNICIAN) DEMO_TECH_EMAIL else DEMO_EMPLOYEE_EMAIL
        return userDao.findByEmail(email) ?: userDao.findFirstByRole(role.name)
    }

    companion object {
        const val DEMO_EMPLOYEE_EMAIL = "user@repair.local"
        const val DEMO_TECH_EMAIL = "tech@repair.local"
        const val DEMO_PASSWORD = "1234"
    }
}
