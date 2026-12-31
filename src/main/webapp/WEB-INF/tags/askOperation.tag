<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<%-- A doctor asks reception for a time in an operating room. --%>
<%@ attribute name="page" required="true" %>
<%@ attribute name="id" required="true" %>
<details class="card" id="form"<c:if test="${not empty problem and param.action eq 'operate'}"> open</c:if>>
    <summary>${f:t('Ask for an operation')}</summary>
    <form method="post" action="${page}" class="fields">
        <input type="hidden" name="action" value="operate"><input type="hidden" name="id" value="${id}">
        <m:field name="operationName" label="Operation" value="" required="true" max="100"/>
        <label class="field"><span>${f:t('How long it takes')}</span>
            <select name="minutes"><c:forEach items="${lengths}" var="l"><option value="${l}"<c:if test="${l eq (empty param.minutes ? 60 : param.minutes)}"> selected</c:if>>${f:length(l)}</option></c:forEach></select></label>
        <m:field name="requestNote" label="Note for reception" value="" max="500"/>
        <label class="tick"><input type="checkbox" name="urgent" value="yes"<c:if test="${not empty problem and not empty param.urgent}"> checked</c:if>>${f:t('Urgent')}</label>
        <button>${f:t('Send to reception')}</button>
    </form>
    <p class="empty">${f:t('Reception chooses the room and the time, and it then shows in your day.')}</p>
</details>
