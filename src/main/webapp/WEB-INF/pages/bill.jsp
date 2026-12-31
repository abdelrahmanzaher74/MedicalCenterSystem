<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<c:set var="mine" value="${me.role eq 'PATIENT'}"/>
<m:page title="Bill" active="bills">
    <div class="head"><h1>${f:t1('Bill {0}', bill.id)}</h1><button class="quiet needs-script" data-print><m:icon name="print"/>${f:t('Print')}</button></div>
    <div class="columns">
    <article class="card sheet">
        <div class="top"><div><strong>${f:t('Medical Center')}</strong><br>${f:t1('Bill {0}', bill.id)}</div><div>${f:day(bill.createdAt)}</div></div>
        <dl class="facts">
            <div><dt>${f:t('Patient')}</dt><dd><bdi><c:out value="${bill.patient.name}"/></bdi></dd></div>
            <div><dt>${f:t('Doctor')}</dt><dd><bdi><c:out value="${f:t(bill.doctor.name)}"/></bdi></dd></div>
        </dl>
        <dl class="sums">
            <c:choose>
                <c:when test="${not empty bill.operation}"><div><dt><c:out value="${f:t(bill.operation.name)}"/></dt><dd>${f:money(bill.amount)}</dd></div></c:when>
                <%-- A bill that was given back after the visit was cancelled is zero, so there is nothing to split --%>
                <c:when test="${not empty bill.visit.service and bill.amount ge bill.visit.service.price}">
                    <div><dt>${f:t('Visit')}</dt><dd>${f:money(bill.amount - bill.visit.service.price)}</dd></div>
                    <div><dt><c:out value="${f:t(bill.visit.service.name)}"/></dt><dd>${f:money(bill.visit.service.price)}</dd></div>
                </c:when>
                <c:otherwise><div><dt>${f:t('Visit')}</dt><dd>${f:money(bill.amount)}</dd></div></c:otherwise>
            </c:choose>
            <c:forEach items="${bill.payments}" var="p">
                <div><dt>${f:t1(empty p.returnedAt ? 'Paid on {0}' : 'Given back, was paid on {0}', f:day(p.paidAt))}&#32;<small><c:out value="${f:t(p.method.name)}"/></small>
                    <c:if test="${not mine and empty p.returnedAt}"><form method="post" action="bill" class="inline" data-confirm="${f:t('Did you give this money back to the patient?')}"><input type="hidden" name="action" value="return"><input type="hidden" name="id" value="${bill.id}"><input type="hidden" name="paymentId" value="${p.id}"><button class="link">${f:t('Give back')}</button></form></c:if></dt>
                    <dd>${empty p.returnedAt ? f:money(-p.amount) : f:money(0)}</dd></div>
            </c:forEach>
            <div class="last"><dt>${f:t('Left to pay')}</dt><dd>${f:money(bill.left)}</dd></div>
        </dl>
        <c:if test="${demo}"><p><small>${f:t('This is a demo. No real money is taken.')}</small></p></c:if>
    </article>
    <c:if test="${not mine and not bill.settled}">
        <form method="post" action="bill" class="card stack">
            <input type="hidden" name="action" value="pay"><input type="hidden" name="id" value="${bill.id}">
            <h2>${f:t('Take a payment')}</h2>
            <m:field name="amount" label="Amount (EGP)" type="number" value="${bill.left}" required="true"/>
            <label class="field"><span>${f:t('Paid with')}</span><select name="methodId"><c:forEach items="${methods}" var="method"><option value="${method.id}"><c:out value="${f:t(method.name)}"/></option></c:forEach></select></label>
            <div><button>${f:t('Save the payment')}</button></div>
        </form>
    </c:if>
    </div>
</m:page>
