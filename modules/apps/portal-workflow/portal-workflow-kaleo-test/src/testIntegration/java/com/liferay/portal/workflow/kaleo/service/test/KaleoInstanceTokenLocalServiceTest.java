/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.portal.kernel.security.auth.CompanyInheritableThreadLocalCallable;
import com.liferay.portal.kernel.test.rule.DataGuard;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.transaction.Propagation;
import com.liferay.portal.kernel.transaction.TransactionConfig;
import com.liferay.portal.kernel.transaction.TransactionInvokerUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.workflow.kaleo.model.KaleoInstanceToken;
import com.liferay.portal.workflow.kaleo.service.KaleoInstanceTokenLocalService;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Guilherme Camacho
 */
@DataGuard(scope = DataGuard.Scope.METHOD)
@RunWith(Arquillian.class)
public class KaleoInstanceTokenLocalServiceTest
	extends BaseKaleoLocalServiceTestCase {

	@Test
	public void testUpdateKaleoInstanceToken() throws Throwable {
		KaleoInstanceToken kaleoInstanceToken = addKaleoInstanceToken(
			addKaleoInstance());

		long kaleoInstanceTokenId =
			kaleoInstanceToken.getKaleoInstanceTokenId();

		CountDownLatch countDownLatch = new CountDownLatch(1);

		FutureTask<Void> futureTask = new FutureTask<>(
			new CompanyInheritableThreadLocalCallable<>(
				() -> {
					try {
						return TransactionInvokerUtil.invoke(
							_transactionConfig,
							() -> {
								_kaleoInstanceTokenLocalService.
									updateKaleoInstanceToken(
										kaleoInstanceTokenId,
										RandomTestUtil.randomLong(),
										RandomTestUtil.randomString());

								countDownLatch.countDown();

								Thread.sleep(1000);

								return null;
							});
					}
					catch (Throwable throwable) {
						return ReflectionUtil.throwException(throwable);
					}
				}));

		Thread thread = new Thread(futureTask);

		thread.start();

		Assert.assertTrue(countDownLatch.await(10, TimeUnit.SECONDS));

		long currentKaleoNodeId = RandomTestUtil.randomLong();

		TransactionInvokerUtil.invoke(
			_transactionConfig,
			() -> _kaleoInstanceTokenLocalService.updateKaleoInstanceToken(
				kaleoInstanceTokenId, currentKaleoNodeId,
				RandomTestUtil.randomString()));

		futureTask.get();

		kaleoInstanceToken =
			_kaleoInstanceTokenLocalService.getKaleoInstanceToken(
				kaleoInstanceTokenId);

		Assert.assertEquals(
			currentKaleoNodeId, kaleoInstanceToken.getCurrentKaleoNodeId());
	}

	private static final TransactionConfig _transactionConfig =
		TransactionConfig.Factory.create(
			Propagation.REQUIRES_NEW, new Class<?>[] {Exception.class});

	@Inject
	private KaleoInstanceTokenLocalService _kaleoInstanceTokenLocalService;

}