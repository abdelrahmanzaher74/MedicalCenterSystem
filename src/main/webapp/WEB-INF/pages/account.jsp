<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="My account">
    <section class="card narrow">
        <h1><bdi><c:out value="${f:t(me.name)}"/></bdi></h1>
        <p>${f:t('You sign in as')}&#32;<strong><bdi><c:out value="${me.username}"/></bdi></strong></p>
        <c:choose>
            <c:when test="${me.demo}"><p class="empty">${f:t('This is a demo account, so its password stays the same for everyone.')}</p></c:when>
            <c:otherwise>
                <h2>${f:t('Change the password')}</h2>
                <form method="post" action="account" class="stack">
                    <m:field name="oldPassword" label="Old password" type="password" required="true" autocomplete="current-password"/>
                    <m:field name="newPassword" label="New password" type="password" required="true" hint="At least 8 characters. You will be signed out on other devices" autocomplete="new-password"/>
                    <button>${f:t('Change password')}</button>
                </form>
            </c:otherwise>
        </c:choose>
    </section>
</m:page>
