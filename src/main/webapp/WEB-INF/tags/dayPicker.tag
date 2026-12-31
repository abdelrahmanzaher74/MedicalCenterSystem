<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<%-- The day before, any day, and the day after. Keep holds what else has to stay in the address. --%>
<%@ attribute name="page" required="true" %>
<%@ attribute name="keep" required="false" %>
<%@ attribute name="keepName" required="false" %>
<%@ attribute name="keepValue" required="false" %>
<form method="get" action="${page}" class="day-picker" data-autosubmit>
    <c:if test="${not empty keepName}"><input type="hidden" name="${keepName}" value="${keepValue}"></c:if>
    <a class="button quiet" href="${page}?day=${f:plusDays(day, -1)}${keep}"><m:icon name="before" flip="true"/><span class="hidden">${f:t('Previous day')}</span></a>
    <label><span class="hidden">${f:t('Day')}</span><input type="date" name="day" value="${day}" required></label>
    <a class="button quiet" href="${page}?day=${f:plusDays(day, 1)}${keep}"><m:icon name="after" flip="true"/><span class="hidden">${f:t('Next day')}</span></a>
    <button class="quiet no-script">${f:t('Show')}</button>
</form>
