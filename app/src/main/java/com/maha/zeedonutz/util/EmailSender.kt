package com.maha.zeedonutz.util

import java.util.Properties
import javax.mail.Authenticator
import javax.mail.Message
import javax.mail.PasswordAuthentication
import javax.mail.Session
import javax.mail.Transport
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object EmailSender {
    // TODO: Put your app's Gmail address here
    private const val SENDER_EMAIL = "maha.asghar1311@gmail.com"

    // TODO: Put your 16-letter Google App Password here (NOT your normal password!)
    private const val SENDER_PASSWORD = "egjonlgyxkpelheq"

    fun sendOrderConfirmation(customerEmail: String, orderId: String, total: Double) {
        val props = Properties()
        props["mail.smtp.auth"] = "true"
        props["mail.smtp.starttls.enable"] = "true"
        props["mail.smtp.host"] = "smtp.gmail.com"
        props["mail.smtp.port"] = "587"

        val session = Session.getInstance(props, object : Authenticator() {
            override fun getPasswordAuthentication(): PasswordAuthentication {
                return PasswordAuthentication(SENDER_EMAIL, SENDER_PASSWORD)
            }
        })

        try {
            val message = MimeMessage(session)
            message.setFrom(InternetAddress(SENDER_EMAIL, "ZeeDonutz App"))
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(customerEmail))
            message.subject = "Order Confirmation: #$orderId"

            val emailBody = """
                Hello Foodie!
                
                Thank you for ordering from ZeeDonutz! 🍩✨
                
                Order Summary:
                ------------------------
                Order ID: #$orderId
                Payment Method: Cash on Delivery (COD)
                Total Amount Paid: Rs. $total
                ------------------------
                
                Your delicious treats are being prepared and will be delivered to your address soon.
                
                Enjoy!
                - The ZeeDonutz Team
            """.trimIndent()

            message.setText(emailBody)
            Transport.send(message) // Sends the email silently!

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    // ✅ NEW: Added the OTP Email Sender for Login
    suspend fun sendOtpEmail(recipientEmail: String, otp: String): Boolean {
        return withContext(Dispatchers.IO) {
            val props = Properties()
            props["mail.smtp.auth"] = "true"
            props["mail.smtp.starttls.enable"] = "true"
            props["mail.smtp.host"] = "smtp.gmail.com"
            props["mail.smtp.port"] = "587"

            val session = Session.getInstance(props, object : Authenticator() {
                override fun getPasswordAuthentication(): PasswordAuthentication {
                    return PasswordAuthentication(SENDER_EMAIL, SENDER_PASSWORD)
                }
            })

            try {
                val message = MimeMessage(session)
                message.setFrom(InternetAddress(SENDER_EMAIL, "ZeeDonutz Security"))
                message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail))
                message.subject = "Your Login OTP Code"

                val emailBody = """
                    Hello,
                    
                    Your 6-digit OTP for logging into ZeeDonutz is: $otp
                    
                    This code will expire in 60 seconds. Please do not share this code with anyone.
                    
                    Thank you,
                    The ZeeDonutz Team
                """.trimIndent()

                message.setText(emailBody)
                Transport.send(message) // Sends the email

                true // Returns true if the email was successfully sent
            } catch (e: Exception) {
                e.printStackTrace()
                false // Returns false if it failed
            }
        }
    }
}