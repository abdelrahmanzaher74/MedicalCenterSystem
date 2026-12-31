<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<%-- Edit and delete buttons at the end of a row. --%>
<%@ attribute name="page" required="true" %>
<%@ attribute name="id" required="true" %>
<%@ attribute name="what" required="true" %>
<div class="row-actions">
    <a class="button quiet" href="${page}?edit=${id}#form">${f:t('Edit')}</a>
    <c:if test="${me.mayDelete()}"><form method="post" action="${page}" data-confirm="<c:out value="${f:t1('Delete {0}? This cannot be undone.', what)}"/>">
        <input type="hidden" name="action" value="delete"><input type="hidden" name="id" value="${id}">
        <button class="quiet danger">${f:t('Delete')}</button>
    </form></c:if>
</div>
