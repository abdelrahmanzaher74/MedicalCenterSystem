<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="Create an account">
    <section class="card narrow">
        <h1>${f:t('Create a patient account')}</h1>
        <c:if test="${demo}"><p class="message note">${f:t('This is a demo. Use a made-up name and phone number, because other visitors can see them.')}</p></c:if>
        <form method="post" action="signup" class="stack">
            <m:field name="name" label="Full name" required="true" max="100" autocomplete="name"/>
            <m:field name="username" label="Username" required="true" max="40" hint="3 to 40 English letters, numbers, dots or dashes" autocomplete="username"/>
            <m:field name="password" label="Password" type="password" required="true" max="100" hint="At least 8 characters" autocomplete="new-password"/>
            <m:field name="phone" label="Phone" max="15"/>
            <m:choice name="gender" label="Gender" options="F:Female,M:Male"/>
            <m:field name="birthDate" label="Birth date" type="date"/>
            <button>${f:t('Create account')}</button>
        </form>
        <p>${f:t('Have an account?')}&#32;<a href="login">${f:t('Sign in')}</a></p>
    </section>
</m:page>
