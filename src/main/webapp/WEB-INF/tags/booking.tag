<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<%-- Booking in two steps: a doctor and a day, then one of the free times. --%>
<%@ attribute name="page" required="true" %>
<%@ attribute name="patientId" required="false" %>
<form method="get" action="${page}#book" class="fields" data-autosubmit>
    <c:if test="${not empty patientId}"><input type="hidden" name="patientId" value="${patientId}"></c:if>
    <label class="field"><span>${f:t('Doctor')}</span>
        <select name="doctorId" required>
            <option value="">${f:t('Choose')}</option>
            <c:forEach items="${doctors}" var="d">
                <option value="${d.id}"<c:if test="${d.id eq doctorId}"> selected</c:if>><c:out value="${f:t(d.name)} · ${f:t(d.specialization)} · ${f:money(d.price)}"/></option>
            </c:forEach>
        </select>
    </label>
    <label class="field"><span>${f:t('Day')}</span><input type="date" name="date" value="${date}" min="${firstDate}" max="${lastDate}" required></label>
    <button class="quiet">${f:t('Show free times')}</button>
</form>
<c:if test="${not empty doctorId}">
    <c:choose>
        <c:when test="${empty slots}"><p class="empty">${f:t1('No free times on {0}. Try another day.', f:day(date))}</p></c:when>
        <c:otherwise>
            <form method="post" action="${page}">
                <input type="hidden" name="action" value="book"><input type="hidden" name="doctorId" value="${doctorId}">
                <input type="hidden" name="date" value="${date}">
                <c:if test="${not empty patientId}"><input type="hidden" name="patientId" value="${patientId}"></c:if>
                <fieldset class="slots"><legend>${f:t1('Free times on {0}', f:day(date))}</legend>
                    <c:forEach items="${slots}" var="slot"><label><input type="radio" name="time" value="${slot}" required><span>${f:time(slot)}</span></label></c:forEach>
                </fieldset>
                <div class="fields">
                    <c:if test="${not empty patientId}"><m:choice name="serviceId" label="Service" items="${services}" none="Visit only"/></c:if>
                    <label class="field"><span>${f:t('Payment at the center')}</span>
                        <select name="methodId"><c:forEach items="${methods}" var="method"><option value="${method.id}"><c:out value="${f:t(method.name)}"/></option></c:forEach></select>
                    </label>
                    <button>${f:t('Book')}</button>
                </div>
            </form>
        </c:otherwise>
    </c:choose>
</c:if>
