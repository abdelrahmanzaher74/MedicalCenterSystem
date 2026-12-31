<%@ page isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<c:set var="status" value="${requestScope['jakarta.servlet.error.status_code']}"/>
<m:page title="${status eq 404 ? 'Not found' : status eq 403 ? 'Not allowed' : 'Something went wrong'}">
    <section class="card narrow">
        <c:choose>
            <c:when test="${status eq 404}"><h1>This page was not found</h1><p>The address may be wrong, or the record was deleted.</p></c:when>
            <c:when test="${status eq 403}"><h1>You cannot open this page</h1><p>Your account does not have access to it.</p></c:when>
            <c:when test="${status eq 400}"><h1>Something in the address is missing</h1><p>Go back and try again.</p></c:when>
            <c:otherwise><h1>Something went wrong on our side</h1><p>Nothing was saved. Try again in a minute.</p></c:otherwise>
        </c:choose>
        <p><a class="button" href="${pageContext.request.contextPath}/home">Back to the first page</a></p>
    </section>
</m:page>
