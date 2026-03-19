package com.udacity.webcrawler.profiler;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

/**
 * A method interceptor that checks whether {@link Method}s are annotated with the {@link Profiled}
 * annotation. If they are, the method interceptor records how long the method invocation took.
 */
final class ProfilingMethodInterceptor implements InvocationHandler {
  private final Object delegate;
  private final Clock clock;
  private final ProfilingState state;

  // TODO: You will need to add more instance fields and constructor arguments to this class.
  ProfilingMethodInterceptor(Object delegate,Clock clock, ProfilingState state) {

    this.clock = Objects.requireNonNull(clock);
    this.state = Objects.requireNonNull(state);
    this.delegate = Objects.requireNonNull(delegate);
  }

  @Override
  public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {

    if (method.getName().equals("equals") && method.getParameterCount() == 1 && method.getParameterTypes()[0] == Object.class) {
      return delegate.equals(args[0]);
    }

    boolean Profiled = method.isAnnotationPresent(Profiled.class);

    if (!Profiled) {
      return method.invoke(delegate,args);
    }
    Instant start = clock.instant();
    try {
      return method.invoke(delegate, args);
    } catch (java.lang.reflect.InvocationTargetException e) {
      throw e.getCause();
    } finally {
        Instant end = clock.instant();
        state.record(delegate.getClass(), method, java.time.Duration.between(start, end));
    }
  }
}
