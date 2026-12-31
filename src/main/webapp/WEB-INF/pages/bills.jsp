<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<c:set var="mine" value="${me.role eq 'PATIENT'}"/>
<m:page title="${mine ? 'My bills' : 'Bills'}" active="bills">
    <div class="head"><div><h1>${f:t(mine ? 'My bills' : 'Bills')}</h1><c:if test="${not mine}"><p>${f:t1('Patients still owe {0}', owed)}</p></c:if></div></div>
    <c:if test="${not mine}">
        <form method="get" action="bills" class="search">
            <label><span class="hidden">${f:t('Search')}</span><input type="search" name="q" value="<c:out value="${param.q}"/>" placeholder="${f:t('Name or phone')}" dir="auto"></label>
            <c:if test="${all}"><input type="hidden" name="show" value="all"></c:if>
            <button class="quiet">${f:t('Search')}</button>
            <a class="button quiet" href="bills${all ? '' : '?show=all'}">${f:t(all ? 'Show unpaid bills only' : 'Show all bills')}</a>
        </form>
    </c:if>
    <c:choose>
        <c:when test="${empty bills}"><p class="empty">${f:t(mine ? 'You have no bills yet.' : 'No bill matches this.')}</p></c:when>
        <c:otherwise>
            <table class="list">
                <thead><tr><th>${f:t('Bill')}</th><c:if test="${not mine}"><th>${f:t('Patient')}</th></c:if><th>${f:t('For')}</th><th>${f:t('Date')}</th><th>${f:t('Amount')}</th><th>${f:t('Left to pay')}</th></tr></thead>
                <tbody>
                <c:forEach items="${bills}" var="b">
                    <tr>
                        <td data-label="${f:t('Bill')}"><a href="bill?id=${b.id}">${b.id}</a></td>
                        <c:if test="${not mine}"><td data-label="${f:t('Patient')}"><a href="bill?id=${b.id}"><bdi><c:out value="${b.patient.name}"/></bdi></a></td></c:if>
                        <td data-label="${f:t('For')}"><span><c:out value="${not empty b.operation ? f:t(b.operation.name) : not empty b.visit.service ? f:t(b.visit.service.name) : f:t('Visit')}"/>&#32;· <bdi><c:out value="${f:t(b.doctor.name)}"/></bdi></span></td>
                        <td data-label="${f:t('Date')}">${f:shortDay(b.createdAt)}</td>
                        <td data-label="${f:t('Amount')}" class="number">${f:money(b.amount)}</td>
                        <td data-label="${f:t('Left to pay')}" class="number"><c:choose><c:when test="${b.settled}"><span class="status done">${f:t('Paid')}</span></c:when><c:otherwise><span class="status owes">${f:money(b.left)}</span></c:otherwise></c:choose></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
            <c:if test="${fn:length(bills) eq 50}"><p class="empty">${f:t('Showing the first 50. Search to find others.')}</p></c:if>
        </c:otherwise>
    </c:choose>
</m:page>
