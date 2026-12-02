package com.hereliesaz.conveyance.auditor

/**
 * The audit did not run, or a judge's answer cannot be used.
 *
 * Every one of these means the same thing to the caller: there is no result. Distinct from a
 * judgement, and treated differently, because "nobody could look" or "somebody answered with
 * nonsense" is not the same as "somebody looked and found nothing wrong", and collapsing them would
 * let a broken setup read as a passing grade.
 *
 * Which subclass says what to fix: [JudgeUnreachable] is the network or the missing local server,
 * [JudgeRejected] is a server that answered no, [JudgeUnreadable] is a server that answered yes with
 * something that is not the reply this audit asked for.
 */
sealed class JudgeFailure(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

/** Nothing answered: no route to the host, a refused connection, or a timeout. */
class JudgeUnreachable(message: String, cause: Throwable? = null) : JudgeFailure(message, cause)

/**
 * Something answered, and refused.
 *
 * [status] is what it said: 401 or 403 is a key that was not accepted, 404 is a model or endpoint
 * that does not exist there, 429 is a rate limit, 5xx is the provider failing.
 */
class JudgeRejected(val status: Int, message: String, cause: Throwable? = null) :
    JudgeFailure(message, cause)

/**
 * Something answered, but not with a usable reply: an empty body, no JSON, a grade that is not a
 * grade. Never defaulted into something benign, because a benign default is a fabricated result.
 */
class JudgeUnreadable(message: String, cause: Throwable? = null) : JudgeFailure(message, cause)
