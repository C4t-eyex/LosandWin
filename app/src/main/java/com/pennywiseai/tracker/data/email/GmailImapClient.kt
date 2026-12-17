package com.pennywiseai.tracker.data.email

import com.sun.mail.imap.IMAPFolder
import java.util.Date
import java.util.Properties
import javax.inject.Inject
import javax.inject.Singleton
import javax.mail.Folder
import javax.mail.Multipart
import javax.mail.Part
import javax.mail.Session
import javax.mail.internet.InternetAddress
import javax.mail.search.AndTerm
import javax.mail.search.ComparisonTerm
import javax.mail.search.FromStringTerm
import javax.mail.search.ReceivedDateTerm

/** Un correo de alertas del banco: remitente, hora de llegada y cuerpo (HTML o texto). */
data class BankEmail(val from: String, val receivedAtMillis: Long, val body: String)

/**
 * LosandWin "Leer correo": lee Gmail por IMAP (TLS) con una contraseña de aplicación.
 * Solo abre carpetas en modo lectura y solo baja los correos del remitente del banco.
 */
@Singleton
class GmailImapClient @Inject constructor() {

    /** Correos de [from] que llegaron desde [since]. Lanza MessagingException si falla. */
    fun fetch(address: String, appPassword: String, from: String, since: Date): List<BankEmail> {
        val props = Properties().apply {
            put("mail.imaps.ssl.checkserveridentity", "true")
            put("mail.imaps.connectiontimeout", "20000")
            put("mail.imaps.timeout", "30000")
        }
        val store = Session.getInstance(props).getStore("imaps")
        store.connect(HOST, address, appPassword)
        try {
            val folder = allMailFolder(store.defaultFolder) ?: store.getFolder("INBOX")
            folder.open(Folder.READ_ONLY)
            try {
                // SINCE de IMAP cuenta por días; la hora exacta se filtra aquí.
                val term = AndTerm(FromStringTerm(from), ReceivedDateTerm(ComparisonTerm.GE, since))
                return folder.search(term)
                    .filter { (it.receivedDate ?: it.sentDate)?.let { d -> !d.before(since) } == true }
                    .mapNotNull { msg ->
                        val sender = (msg.from?.firstOrNull() as? InternetAddress)?.address ?: return@mapNotNull null
                        val at = (msg.receivedDate ?: msg.sentDate).time
                        textOf(msg)?.let { BankEmail(sender, at, it) }
                    }
            } finally {
                folder.close(false)
            }
        } finally {
            store.close()
        }
    }

    // "Todos" / "All Mail" (atributo \All): también ve correos archivados por un filtro.
    private fun allMailFolder(root: Folder): Folder? =
        root.list("*").firstOrNull { f -> (f as? IMAPFolder)?.attributes?.contains("\\All") == true }

    // Primero el HTML: el texto plano de estos correos no deja ubicar la frase del movimiento.
    private fun textOf(part: Part): String? = firstOfType(part, "text/html") ?: firstOfType(part, "text/plain")

    private fun firstOfType(part: Part, type: String): String? = when {
        part.isMimeType(type) -> part.content as? String
        part.isMimeType("multipart/*") -> {
            val mp = part.content as Multipart
            (0 until mp.count).asSequence().mapNotNull { firstOfType(mp.getBodyPart(it), type) }.firstOrNull()
        }
        else -> null
    }

    private companion object {
        const val HOST = "imap.gmail.com"
    }
}
