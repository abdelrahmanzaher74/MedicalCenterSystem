<%@ page isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<c:set var="status" value="${requestScope['jakarta.servlet.error.status_code']}"/>
<m:page title="${status eq 404 ? 'Not found' : status eq 403 ? 'Not allowed' : 'Something went wrong'}">
    <section class="card narrow">
        <c:choose>
            <c:when test="${status eq 404}"><h1>${f:t('This page was not found')}</h1><p>${f:t('The address may be wrong, or the record was deleted.')}</p></c:when>
            <c:when test="${status eq 403}"><h1>${f:t('You cannot open this page')}</h1><p>${f:t('Your account does not have access to it.')}</p></c:when>
            <c:when test="${status eq 400}"><h1>${f:t('Something in the address is missing')}</h1><p>${f:t('Go back and try again.')}</p></c:when>
            <c:otherwise><h1>${f:t('Something went wrong on our side')}</h1><p>${f:t('Nothing was saved. Try again in a minute.')}</p></c:otherwise>
        </c:choose>
        <p><a class="button" href="${pageContext.request.contextPath}/home">${f:t('Back to the first page')}</a></p>
    </section>
</m:page>
