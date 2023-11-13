/*
 * (c) the authors Licensed under the Apache License, Version 2.0.
 */

package org.roaringbitmap;

import org.roaringbitmap.FastAggregation.WorkShyOrStrategy.Algorithm;

import java.util.*;


/**
 * Fast algorithms to aggregate many bitmaps.
 *
 * @author Daniel Lemire
 */
public final class FastAggregation {


  /**
   * Compute the AND aggregate.
   *
   * In practice, calls {#link naive_and}
   *
   * @param bitmaps input bitmaps
   * @return aggregated bitmap
   */
  public static RoaringBitmap and(Iterator<? extends RoaringBitmap> bitmaps) {
    return naive_and(bitmaps);
  }

  /**
   * Compute the AND aggregate.
   *
   *
   * @param bitmaps input bitmaps
   * @return aggregated bitmap
   */
  public static RoaringBitmap and(RoaringBitmap... bitmaps) {
    if (bitmaps.length > 10) {
      return workShyAnd(new long[1024], bitmaps);
    }
    return naive_and(bitmaps);
  }

  /**
   * Compute the AND aggregate.
   *
   * @param aggregationBuffer a buffer for aggregation
   * @param bitmaps input bitmaps
   * @return aggregated bitmap
   */
  public static RoaringBitmap and(long[] aggregationBuffer, RoaringBitmap... bitmaps) {
    if (bitmaps.length > 10) {
      if(aggregationBuffer.length < 1024) {
        throw new IllegalArgumentException("buffer should have at least 1024 elements.");
      }
      try {
        return workShyAnd(aggregationBuffer, bitmaps);
      } finally {
        Arrays.fill(aggregationBuffer, 0L);
      }
    }
    return naive_and(bitmaps);
  }

  /**
   * Compute cardinality of the AND aggregate.
   *
   * @param bitmaps input bitmaps
   * @return aggregated cardinality
   */
  public static int andCardinality(RoaringBitmap... bitmaps) {
    switch (bitmaps.length) {
      case 0:
        return 0;
      case 1:
        return bitmaps[0].getCardinality();
      case 2:
        return RoaringBitmap.andCardinality(bitmaps[0], bitmaps[1]);
      default:
        return workShyAndCardinality(bitmaps);
    }
  }

  /**
   * Computes cardinality of the AND NOT aggregate.
   *
   * @param bitmaps input bitmaps
   * @return aggregated cardinality
   */
  public static int andNotCardinality(RoaringBitmap... bitmaps) {
    switch (bitmaps.length) {
      case 0:
        // fall through
      case 1:
        return 0;
      case 2:
        return RoaringBitmap.andNotCardinality(bitmaps[0], bitmaps[1]);
      default:
        return workShyAndNotCardinality(bitmaps);
    }
  }

  /**
   * Compute cardinality of the OR aggregate.
   *
   * @param bitmaps input bitmaps
   * @return aggregated cardinality
   */
  public static int orCardinality(RoaringBitmap... bitmaps) {
    switch (bitmaps.length) {
      case 0:
        return 0;
      case 1:
        return bitmaps[0].getCardinality();
      case 2:
        return RoaringBitmap.orCardinality(bitmaps[0], bitmaps[1]);
      default:
        return horizontalOrCardinality(bitmaps);
    }
  }

  /**
   * Calls naive_or.
   *
   * @param bitmaps input bitmaps
   * @return aggregated bitmap
   */
  @Deprecated
  public static RoaringBitmap horizontal_or(Iterator<? extends RoaringBitmap> bitmaps) {
    return naive_or(bitmaps);
  }


  /**
   * Minimizes memory usage while computing the or aggregate on a moderate number of bitmaps.
   *
   * This function runs in linearithmic (O(n log n)) time with respect to the number of bitmaps.
   *
   * @param bitmaps input bitmaps
   * @return aggregated bitmap
   * @see #or(RoaringBitmap...)
   */
  public static RoaringBitmap horizontal_or(List<? extends RoaringBitmap> bitmaps) {
    RoaringBitmap answer = new RoaringBitmap();
    if (bitmaps.isEmpty()) {
      return answer;
    }
    PriorityQueue<ContainerPointer> pq = new PriorityQueue<>(bitmaps.size());
    for (int k = 0; k < bitmaps.size(); ++k) {
      ContainerPointer x = bitmaps.get(k).highLowContainer.getContainerPointer();
      if (x.getContainer() != null) {
        pq.add(x);
      }
    }

    while (!pq.isEmpty()) {
      ContainerPointer x1 = pq.poll();
      if (pq.isEmpty() || (pq.peek().key() != x1.key())) {
        answer.highLowContainer.append(x1.key(), x1.getContainer().clone());
        x1.advance();
        if (x1.getContainer() != null) {
          pq.add(x1);
        }
        continue;
      }
      ContainerPointer x2 = pq.poll();
      Container newc = x1.getContainer().lazyOR(x2.getContainer());
      while (!pq.isEmpty() && (pq.peek().key() == x1.key())) {

        ContainerPointer x = pq.poll();
        newc = newc.lazyIOR(x.getContainer());
        x.advance();
        if (x.getContainer() != null) {
          pq.add(x);
        } else if (pq.isEmpty()) {
          break;
        }
      }
      newc = newc.repairAfterLazy();
      answer.highLowContainer.append(x1.key(), newc);
      x1.advance();
      if (x1.getContainer() != null) {
        pq.add(x1);
      }
      x2.advance();
      if (x2.getContainer() != null) {
        pq.add(x2);
      }
    }
    return answer;
  }

  /**
   * Minimizes memory usage while computing the or aggregate on a moderate number of bitmaps.
   *
   * This function runs in linearithmic (O(n log n)) time with respect to the number of bitmaps.
   *
   * @param bitmaps input bitmaps
   * @return aggregated bitmap
   * @see #or(RoaringBitmap...)
   */
  public static RoaringBitmap horizontal_or(RoaringBitmap... bitmaps) {
    RoaringBitmap answer = new RoaringBitmap();
    if (bitmaps.length == 0) {
      return answer;
    }
    PriorityQueue<ContainerPointer> pq = new PriorityQueue<>(bitmaps.length);
    for (int k = 0; k < bitmaps.length; ++k) {
      ContainerPointer x = bitmaps[k].highLowContainer.getContainerPointer();
      if (x.getContainer() != null) {
        pq.add(x);
      }
    }

    while (!pq.isEmpty()) {
      ContainerPointer x1 = pq.poll();
      if (pq.isEmpty() || (pq.peek().key() != x1.key())) {
        answer.highLowContainer.append(x1.key(), x1.getContainer().clone());
        x1.advance();
        if (x1.getContainer() != null) {
          pq.add(x1);
        }
        continue;
      }
      ContainerPointer x2 = pq.poll();
      Container newc = x1.getContainer().lazyOR(x2.getContainer());
      while (!pq.isEmpty() && (pq.peek().key() == x1.key())) {

        ContainerPointer x = pq.poll();
        newc = newc.lazyIOR(x.getContainer());
        x.advance();
        if (x.getContainer() != null) {
          pq.add(x);
        } else if (pq.isEmpty()) {
          break;
        }
      }
      newc = newc.repairAfterLazy();
      answer.highLowContainer.append(x1.key(), newc);
      x1.advance();
      if (x1.getContainer() != null) {
        pq.add(x1);
      }
      x2.advance();
      if (x2.getContainer() != null) {
        pq.add(x2);
      }
    }
    return answer;
  }


  /**
   * Minimizes memory usage while computing the xor aggregate on a moderate number of bitmaps.
   *
   * This function runs in linearithmic (O(n log n)) time with respect to the number of bitmaps.
   *
   * @param bitmaps input bitmaps
   * @return aggregated bitmap
   * @see #xor(RoaringBitmap...)
   */
  public static RoaringBitmap horizontal_xor(RoaringBitmap... bitmaps) {
    RoaringBitmap answer = new RoaringBitmap();
    if (bitmaps.length == 0) {
      return answer;
    }
    PriorityQueue<ContainerPointer> pq = new PriorityQueue<>(bitmaps.length);
    for (int k = 0; k < bitmaps.length; ++k) {
      ContainerPointer x = bitmaps[k].highLowContainer.getContainerPointer();
      if (x.getContainer() != null) {
        pq.add(x);
      }
    }

    while (!pq.isEmpty()) {
      ContainerPointer x1 = pq.poll();
      if (pq.isEmpty() || (pq.peek().key() != x1.key())) {
        answer.highLowContainer.append(x1.key(), x1.getContainer().clone());
        x1.advance();
        if (x1.getContainer() != null) {
          pq.add(x1);
        }
        continue;
      }
      ContainerPointer x2 = pq.poll();
      Container newc = x1.getContainer().xor(x2.getContainer());
      while (!pq.isEmpty() && (pq.peek().key() == x1.key())) {
        ContainerPointer x = pq.poll();
        newc = newc.ixor(x.getContainer());
        x.advance();
        if (x.getContainer() != null) {
          pq.add(x);
        } else if (pq.isEmpty()) {
          break;
        }
      }
      answer.highLowContainer.append(x1.key(), newc);
      x1.advance();
      if (x1.getContainer() != null) {
        pq.add(x1);
      }
      x2.advance();
      if (x2.getContainer() != null) {
        pq.add(x2);
      }
    }
    return answer;
  }


  /**
   * Compute overall AND between bitmaps two-by-two.
   *
   * Performance hint: if you have very large and tiny bitmaps,
   * it may be beneficial performance-wise to put a tiny bitmap
   * in first position.
   *
   * This function runs in linear time with respect to the number of bitmaps.
   *
   * @param bitmaps input bitmaps
   * @return aggregated bitmap
   */
  public static RoaringBitmap naive_and(Iterator<? extends RoaringBitmap> bitmaps) {
    if (!bitmaps.hasNext()) {
      return new RoaringBitmap();
    }
    RoaringBitmap answer = bitmaps.next().clone();
    while (bitmaps.hasNext() && !answer.isEmpty()) {
      answer.and(bitmaps.next());
    }
    return answer;
  }


  /**
   * Compute overall AND between bitmaps two-by-two.
   *
   * Performance hint: if you have very large and tiny bitmaps,
   * it may be beneficial performance-wise to put a tiny bitmap
   * in first position.
   *
   * This function runs in linear time with respect to the number of bitmaps.
   *
   * @param bitmaps input bitmaps
   * @return aggregated bitmap
   */
  public static RoaringBitmap naive_and(RoaringBitmap... bitmaps) {
    if (bitmaps.length == 0) {
      return new RoaringBitmap();
    }
    RoaringBitmap smallest = bitmaps[0];
    for (int i = 1; i < bitmaps.length; i++) {
      RoaringBitmap bitmap = bitmaps[i];
      if (bitmap.highLowContainer.size() < smallest.highLowContainer.size()) {
        smallest = bitmap;
      }
    }
    RoaringBitmap answer = smallest.clone();
    for (int k = 0; k < bitmaps.length && !answer.isEmpty(); ++k) {
      if (bitmaps[k] != smallest) {
        answer.and(bitmaps[k]);
      }
    }
    return answer;
  }

  /**
   * Creates bitmap from the difference of value range and bitmaps by default strategy
   * {@link FastAggregation#DEFAULT_RANGE_AND_NOT_STRATEGY}. If custom strategy is needed use 
   * {@link FastAggregation#rangeAndNot(long, long, WorkShyOrStrategy, RoaringBitmap...)}.
   * 
   * @param min minimum of the range
   * @param max maximum of the range
   * @param bitmaps bitmaps, whose values are removed from the result
   * @return the difference of value range and bitmaps 
   */
  public static RoaringBitmap rangeAndNot(long min, long max, RoaringBitmap... bitmaps) {
    return rangeAndNot(min, max, DEFAULT_RANGE_AND_NOT_STRATEGY, bitmaps);
  }

  /** Creates bitmap from the difference of value range and bitmaps.
   * 
   * @param min minimum of the range
   * @param max maximum of the range
   * @param strategy strategy 
   * @param bitmaps bitmaps, whose values are removed from the result
   * @return the difference of value range and bitmaps 
   */
  public static RoaringBitmap rangeAndNot(long min, long max, WorkShyOrStrategy strategy, RoaringBitmap... bitmaps) {
    if (strategy.algorithm == Algorithm.ON_RANGE_APPLY_AND_NOT) {
      return workShyAndNot(min, max, strategy, bitmaps);
    } if (strategy.algorithm == Algorithm.ON_RANGE_APPLY_AND_NOT_KEYS_ON_BITMAP) {
      return workShyAndNotKeysOnBitmap(min, max, strategy, bitmaps);
    } else {
      RoaringBitmap union = (strategy.algorithm == Algorithm.OR_THEN_NOT_IN_RANGE_KEYS_ON_BITMAP
          || strategy.algorithm == Algorithm.NEGATE_FIRST_OR_THEN_NOT_IN_RANGE_KEYS_ON_BITMAP)
        ? workShyOrKeysOnBitmap(min, max, strategy, bitmaps) : workShyOr(min, max, strategy, bitmaps);
      if (!strategy.negateFirst()) {
        rangeAndNot(min, max, union);
      }
      return union;
    }
  }

  /** Creates bitmap with negated values within range, alternatively it can be said the 
   * difference of values range and one bitmap. 
   *
   * @param min minimum of the range
   * @param max maximum of the range
   * @param bitmap source bitmap
   * @return negated bitmap
   */
  public static RoaringBitmap rangeAndNot(long min, long max, RoaringBitmap bitmap) {
    int firstIndex = Util.highbits(min);
    int lastIndex = Util.highbits(max);

    Container first = bitmap.highLowContainer.values[firstIndex];
    first.inot(Util.lowbits(min), 1 << 16);

    for (int i = firstIndex + 1; i < lastIndex; i++) {
      Container container = bitmap.highLowContainer.values[i];
      container.inot(0, 1 << 16);
    }

    Container last = bitmap.highLowContainer.values[lastIndex];
    last.inot(0, Util.lowbits(max));
    
    return bitmap;
  }

  private static RoaringBitmap workShyOrKeysOnBitmap(long min, long max, WorkShyOrStrategy strategy, RoaringBitmap[] bitmaps) {
    // TODO add missing code
    Container[] containers = new Container[0];
    char[] keys = new char[0];

    RoaringArray ra = new RoaringArray(
        keys,
        containers,
        containers.length);
    return new RoaringBitmap(ra);
  }
  
  private static RoaringBitmap workShyOr(long min, long max, WorkShyOrStrategy strategy, RoaringBitmap[] bitmaps) {
    char minKey = Util.highbits(min);
    char maxKey = Util.highbits(max);
    char minIndex = Util.lowbits(min);
    char maxIndex = Util.lowbits(max);

    PriorityQueue<OrderedContainer> accumulated = new PriorityQueue<>();
    int[] endIndexes = new int[bitmaps.length];
    for (int i = 0; i < bitmaps.length; ++i) {
      RoaringBitmap bitmap = bitmaps[i];
      char[] keys = bitmap.highLowContainer.keys;
      int lastIndex = bitmap.highLowContainer.size;
      int startIndex = Util.unsignedBinarySearch(keys, 0,
          lastIndex, minKey);
      if (startIndex < 0) {
        startIndex = -startIndex - 1;
      }
      if (startIndex < lastIndex) {
        int endIndex = Util.unsignedBinarySearch(bitmap.highLowContainer.keys, startIndex,
            bitmap.highLowContainer.size, maxKey);
        if (endIndex < 0) {
          endIndex = -endIndex - 1;
        }
        if (endIndex > 0) {
          endIndexes[i] = endIndex;
          char startKey = keys[startIndex];
          accumulated.add(new OrderedContainer(startKey, i, startIndex, strategy.getRanker().getRank(bitmap.highLowContainer.values[startIndex])));
        }
      }
    }
    if (accumulated.isEmpty()) {
      return new RoaringBitmap();
    }

    List<Character> keys = new ArrayList<>();
    List<Container> containers = new ArrayList<>();
    OrderedContainer firstOc = accumulated.poll();
    Container temp = bitmaps[firstOc.bitmapIndex].highLowContainer.values[firstOc.containerIndex];
    if (strategy.negateFirst()) {
      temp.inot(0, 1 << 16);
    }
    char previousKey = firstOc.key, currentKey = firstOc.key, firstKey = firstOc.key;
    while (!accumulated.isEmpty()) {
      OrderedContainer oc = accumulated.poll();
      RoaringBitmap bitmap = bitmaps[oc.bitmapIndex];
      currentKey = bitmap.highLowContainer.keys[oc.containerIndex];
      if (currentKey != previousKey) {
        if (!strategy.negateFirst() && previousKey == firstKey) {
          temp.iand(new RunContainer(minIndex, 1 << 16));
        }
        previousKey = currentKey;
        keys.add(currentKey);
        containers.add(temp);// TODO repairAfterLazy()?
        temp.clear();
      } else {
        Container nextContainer = bitmap.highLowContainer.values[oc.containerIndex].inot(1, 2);
        if (strategy.negateFirst()) {
          nextContainer.inot(0, 1 << 16);
        }
        Container or = temp.lazyIOR(nextContainer);
        if (or != temp) {
          temp = or;
        }
      }
      if (oc.containerIndex < endIndexes[oc.bitmapIndex]) {
        char nextKey = bitmap.highLowContainer.keys[oc.containerIndex];
        Container nextContainer = bitmap.highLowContainer.values[oc.containerIndex];
        oc.next(nextKey, strategy.ranker.getRank(nextContainer));
        accumulated.add(oc);
      }
    }
    if (!temp.isEmpty()) {
      if (!strategy.negateFirst()) {
        temp.iand(new RunContainer(0, maxIndex));
      }
      keys.add(currentKey);
      containers.add(temp);// TODO repairAfterLazy()?
    }

    RoaringArray ra = new RoaringArray(
        asArrayOfChars(keys),
        containers.toArray(new Container[0]),
        containers.size());
    return new RoaringBitmap(ra);
  }

  private static char[] asArrayOfChars(List<Character> list) {
    char[] result = new char[list.size()];
    for (int i = 0; i < list.size(); i++) {
      result[i] = list.get(i);
    }
    return result;
  }

  private static RoaringBitmap workShyAndNot(long min, long max, WorkShyOrStrategy strategy, RoaringBitmap[] bitmaps) {
    // TODO missing code
    return null;
  }
  private static RoaringBitmap workShyAndNotKeysOnBitmap(long min, long max, WorkShyOrStrategy strategy, RoaringBitmap[] bitmaps) {
    // TODO missing code
    return null;
  }

  /**
   * Computes the intersection by first intersecting the keys, avoids
   * materialising containers.
   *
   * @param buffer an 8KB buffer
   * @param bitmaps the inputs
   * @return the intersection of the bitmaps
   */
  public static RoaringBitmap workShyAnd(long[] buffer, RoaringBitmap... bitmaps) {
    return workShyAnd(buffer, null, false, bitmaps);
  }

  /**
   * Computes the difference by differentiating the keys first, avoids materialising containers.
   *
   * @param buffer  an 8KB buffer
   * @param minuend the bitmap, which the difference is done from (minuend)
   * @param bitmaps the inputs
   * @return the difference of one bitmap with set of bitmaps
   */
  // FIXME separate implementation for workShyAndNot
  public static RoaringBitmap workShyAndNot(long[] buffer, RoaringBitmap minuend, RoaringBitmap... bitmaps) {
    return workShyAnd(buffer, minuend, true, bitmaps);
  }

  private static RoaringBitmap workShyAnd(long[] buffer, RoaringBitmap minuend, boolean andNot, RoaringBitmap... bitmaps) {
    long[] words = buffer;
    boolean isMinuendPresent = minuend == null;
    int offset = isMinuendPresent ? 1 : 0;
    RoaringBitmap first = isMinuendPresent ? bitmaps[0] : minuend;
    for (int i = 0; i < first.highLowContainer.size; ++i) {
      char key = first.highLowContainer.keys[i];
      words[key >>> 6] |= 1L << key;
    }
    int numContainers = first.highLowContainer.size;
    for (int i = offset; i < bitmaps.length && numContainers > 0; ++i) {
      numContainers = Util.bitmapAndArray(words,
          bitmaps[i].highLowContainer.keys, bitmaps[i].highLowContainer.size, andNot);
    }
    if (numContainers == 0) {
      return new RoaringBitmap();
    }
    char[] keys = new char[numContainers];
    int base = 0;
    int pos = 0;
    for (long word : words) {
      while (word != 0L) {
        keys[pos++] = (char) (base + Long.numberOfTrailingZeros(word));
        word &= (word - 1);
      }
      base += 64;
    }
    Container[][] containers = new Container[numContainers][bitmaps.length];
    for (int i = offset; i < bitmaps.length; ++i) {
      RoaringBitmap bitmap = bitmaps[i];
      int position = 0;
      for (int j = 0; j < bitmap.highLowContainer.size; ++j) {
        char key = bitmap.highLowContainer.keys[j];
        if ((words[key >>> 6] & (1L << key)) != 0) {
          containers[position++][i] = bitmap.highLowContainer.values[j];
        }
      }
    }

    RoaringArray array =
            new RoaringArray(keys, new Container[numContainers], 0);
    for (int i = 0; i < numContainers; ++i) {
      Container[] slice = containers[i];
      Container tmp;
      if (isMinuendPresent) {
        tmp = first.highLowContainer.getContainerAtIndex(keys[i]).clone();
      } else {
        Arrays.fill(words, -1L);
        tmp = new BitmapContainer(words, -1);
      }
      for (Container container : slice) {
        // We only assign to 'tmp' when 'tmp != tmp.iand(container)'
        // as a garbage-collection optimization: we want to avoid
        // the write barrier. (Richard Startin)
        Container and = andNot ? tmp.iandNot(container) : tmp.iand(container);
        if (and != tmp) {
          tmp = and;
        }
      }
      tmp = tmp.repairAfterLazy();
      if (!tmp.isEmpty()) {
        array.append(keys[i], tmp instanceof BitmapContainer ? tmp.clone() : tmp);
      }
    }
    return new RoaringBitmap(array);
  }

  private static int workShyAndCardinality(RoaringBitmap... bitmaps) {
    return workShyAndCardinality(false, bitmaps);
  }

  private static int workShyAndNotCardinality(RoaringBitmap... bitmaps) {
    return workShyAndCardinality(true, bitmaps);
  }

  private static int workShyAndCardinality(boolean andNot, RoaringBitmap... bitmaps) {
    long[] words = new long[1024];
    RoaringBitmap first = bitmaps[0];
    for (int i = 0; i < first.highLowContainer.size; ++i) {
      char key = first.highLowContainer.keys[i];
      words[key >>> 6] |= 1L << key;
    }
    int numKeys = first.highLowContainer.size;
    for (int i = 1; i < bitmaps.length && numKeys > 0; ++i) {
      numKeys = Util.bitmapAndArray(words,
          bitmaps[i].highLowContainer.keys, bitmaps[i].highLowContainer.size, andNot);
    }
    if (numKeys == 0) {
      return 0;
    }
    char[] keys = new char[numKeys];
    int base = 0;
    int pos = 0;
    for (long word : words) {
      while (word != 0L) {
        keys[pos++] = (char)(base + Long.numberOfTrailingZeros(word));
        word &= (word - 1);
      }
      base += 64;
    }
    int cardinality = 0;
    for (int i = 0; i < numKeys; i++) {
      Arrays.fill(words, -1L);
      Container tmp = new BitmapContainer(words, -1);
      for (RoaringBitmap bitmap : bitmaps) {
        int index = bitmap.highLowContainer.getIndex(keys[i]);
        if (index < 0) {
          continue;
        }
        Container container = bitmap.highLowContainer.getContainerAtIndex(index);
        // We only assign to 'tmp' when 'tmp != tmp.iand(container)'
        // as a garbage-collection optimization: we want to avoid
        // the write barrier. (Richard Startin)
        Container and = andNot ? tmp.iandNot(container) : tmp.iand(container);
        if (and != tmp) {
          tmp = and;
        }
      }
      cardinality += tmp.repairAfterLazy().getCardinality();
    }
    return cardinality;
  }

  private static int horizontalOrCardinality(RoaringBitmap... bitmaps) {
    long[] words = new long[1024];
    int minKey = Character.MAX_VALUE;
    int maxKey = Character.MIN_VALUE;
    for (RoaringBitmap bitmap : bitmaps) {
      for (int i = 0; i < bitmap.highLowContainer.size(); i++) {
        char key = bitmap.highLowContainer.getKeyAtIndex(i);
        words[key >>> 6] |= 1L << key;
        minKey = Math.min(minKey, key);
        maxKey = Math.max(maxKey, key);
      }
    }
    int numKeys = Util.cardinalityInBitmapRange(words, minKey, maxKey + 1);
    char[] keys = new char[numKeys];
    int base = 0;
    int pos = 0;
    for (long word : words) {
      while (word != 0L) {
        keys[pos++] = (char)(base + Long.numberOfTrailingZeros(word));
        word &= (word - 1);
      }
      base += 64;
    }

    int cardinality = 0;
    for (char key : keys) {
      Arrays.fill(words, 0);
      Container tmp = new BitmapContainer(words, -1);
      for (RoaringBitmap bitmap : bitmaps) {
        int index = bitmap.highLowContainer.getIndex(key);
        if (index < 0) {
          continue;
        }
        Container container = bitmap.highLowContainer.getContainerAtIndex(index);
        Container or = tmp.lazyIOR(container);
        if (or != tmp) {
          tmp = or;
        }
      }
      cardinality += tmp.repairAfterLazy().getCardinality();
    }
    return cardinality;
  }



  /**
   * Computes the intersection by first intersecting the keys, avoids
   * materialising containers, limits memory usage.  You must provide a long[] array
   * of length at least 1024, initialized with zeroes. We do not check whether the array
   * is initialized with zeros: it is the caller's responsability.
   * You should expect this function to be slower than workShyAnd and the reduction
   * in memory usage might be small.
   *
   * @param buffer should be a 1024-long array
   * @param bitmaps the inputs
   * @return the intersection of the bitmaps
   */
  public static RoaringBitmap workAndMemoryShyAnd(long[] buffer, RoaringBitmap... bitmaps) {
    return workAndMemoryShyAnd(buffer, false, bitmaps);
  }
  public static RoaringBitmap workAndMemoryShyAndNot(long[] buffer, RoaringBitmap... bitmaps) {
    return workAndMemoryShyAnd(buffer, true, bitmaps);
  }
  private static RoaringBitmap workAndMemoryShyAnd(long[] buffer, boolean andNot, RoaringBitmap... bitmaps) {
    if(buffer.length < 1024) {
      throw new IllegalArgumentException("buffer should have at least 1024 elements.");
    } 
    long[] words = buffer;
    RoaringBitmap first = bitmaps[0];
    for (int i = 0; i < first.highLowContainer.size; ++i) {
      char key = first.highLowContainer.keys[i];
      words[key >>> 6] |= 1L << key;
    }
    int numContainers = first.highLowContainer.size;
    for (int i = 1; i < bitmaps.length && numContainers > 0; ++i) {
      numContainers = Util.bitmapAndArray(words,
              bitmaps[i].highLowContainer.keys, bitmaps[i].highLowContainer.size, andNot);
    }
    if (numContainers == 0) {
      return new RoaringBitmap();
    }
    char[] keys = new char[numContainers];
    int base = 0;
    int pos = 0;
    for (long word : words) {
      while (word != 0L) {
        keys[pos++] = (char)(base + Long.numberOfTrailingZeros(word));
        word &= (word - 1);
      }
      base += 64;
    }
    RoaringArray array =
            new RoaringArray(keys, new Container[numContainers], 0);
    for (int i = 0; i < numContainers; ++i) {
      char MatchingKey = keys[i];
      Arrays.fill(words, -1L);
      Container tmp = new BitmapContainer(words, -1);
      for(RoaringBitmap bitmap: bitmaps) {
        int idx = bitmap.highLowContainer.getIndex(MatchingKey);
        if(idx < 0) {
          continue;
        }
        Container container = bitmap.highLowContainer.getContainerAtIndex(idx);
        // We only assign to 'tmp' when 'tmp != tmp.iand(container)'
        // as a garbage-collection optimization: we want to avoid
        // the write barrier. (Richard Startin)
        Container and = andNot ? tmp.iandNot(container) : tmp.iand(container);
        if (and != tmp) {
          tmp = and;
        }
      }
      tmp = tmp.repairAfterLazy();
      if (!tmp.isEmpty()) {
        array.append(keys[i], tmp instanceof BitmapContainer ? tmp.clone() : tmp);
      }
    }
    return new RoaringBitmap(array);
  }

  /**
   * Compute overall OR between bitmaps two-by-two.
   *
   * This function runs in linear time with respect to the number of bitmaps.
   *
   * @param bitmaps input bitmaps
   * @return aggregated bitmap
   */
  public static RoaringBitmap naive_or(Iterator<? extends RoaringBitmap> bitmaps) {
    RoaringBitmap answer = new RoaringBitmap();
    while (bitmaps.hasNext()) {
      answer.naivelazyor(bitmaps.next());
    }
    answer.repairAfterLazy();
    return answer;
  }

  /**
   * Compute overall OR between bitmaps two-by-two.
   *
   * This function runs in linear time with respect to the number of bitmaps.
   *
   * @param bitmaps input bitmaps
   * @return aggregated bitmap
   */
  public static RoaringBitmap naive_or(RoaringBitmap... bitmaps) {
    RoaringBitmap answer = new RoaringBitmap();
    for (int k = 0; k < bitmaps.length; ++k) {
      answer.naivelazyor(bitmaps[k]);
    }
    answer.repairAfterLazy();
    return answer;
  }


  /**
   * Compute overall XOR between bitmaps two-by-two.
   *
   * This function runs in linear time with respect to the number of bitmaps.
   *
   * @param bitmaps input bitmaps
   * @return aggregated bitmap
   */
  public static RoaringBitmap naive_xor(Iterator<? extends RoaringBitmap> bitmaps) {
    RoaringBitmap answer = new RoaringBitmap();
    while (bitmaps.hasNext()) {
      answer.xor(bitmaps.next());
    }
    return answer;
  }


  /**
   * Compute overall XOR between bitmaps two-by-two.
   *
   * This function runs in linear time with respect to the number of bitmaps.
   *
   * @param bitmaps input bitmaps
   * @return aggregated bitmap
   */
  public static RoaringBitmap naive_xor(RoaringBitmap... bitmaps) {
    RoaringBitmap answer = new RoaringBitmap();
    for (int k = 0; k < bitmaps.length; ++k) {
      answer.xor(bitmaps[k]);
    }
    return answer;
  }

  /**
   * Compute overall OR between bitmaps.
   *
   *
   * @param bitmaps input bitmaps
   * @return aggregated bitmap
   */
  public static RoaringBitmap or(Iterator<? extends RoaringBitmap> bitmaps) {
    return naive_or(bitmaps);
  }

  /**
   * Compute overall OR between bitmaps.
   *
   *
   * @param bitmaps input bitmaps
   * @return aggregated bitmap
   */
  public static RoaringBitmap or(RoaringBitmap... bitmaps) {
    return naive_or(bitmaps);
  }

  /**
   * Uses a priority queue to compute the or aggregate.
   *
   * This function runs in linearithmic (O(n log n)) time with respect to the number of bitmaps.
   *
   * @param bitmaps input bitmaps
   * @return aggregated bitmap
   * @see #horizontal_or(RoaringBitmap...)
   */
  public static RoaringBitmap priorityqueue_or(Iterator<? extends RoaringBitmap> bitmaps) {
    if (!bitmaps.hasNext()) {
      return new RoaringBitmap();
    }
    // we buffer the call to getSizeInBytes(), hence the code complexity
    ArrayList<RoaringBitmap> buffer = new ArrayList<>();
    while (bitmaps.hasNext()) {
      buffer.add(bitmaps.next());
    }
    final long[] sizes = new long[buffer.size()];
    final boolean[] istmp = new boolean[buffer.size()];
    for (int k = 0; k < sizes.length; ++k) {
      sizes[k] = buffer.get(k).getLongSizeInBytes();
    }
    PriorityQueue<Integer> pq = new PriorityQueue<>(128, new Comparator<Integer>() {
      @Override
      public int compare(Integer a, Integer b) {
        return (int) (sizes[a] - sizes[b]);
      }
    });
    for (int k = 0; k < sizes.length; ++k) {
      pq.add(k);
    }
    while (pq.size() > 1) {
      Integer x1 = pq.poll();
      Integer x2 = pq.poll();
      if (istmp[x2] && istmp[x1]) {
        buffer.set(x1, RoaringBitmap.lazyorfromlazyinputs(buffer.get(x1), buffer.get(x2)));
        sizes[x1] = buffer.get(x1).getLongSizeInBytes();
        istmp[x1] = true;
        pq.add(x1);
      } else if (istmp[x2]) {
        buffer.get(x2).lazyor(buffer.get(x1));
        sizes[x2] = buffer.get(x2).getLongSizeInBytes();
        pq.add(x2);
      } else if (istmp[x1]) {
        buffer.get(x1).lazyor(buffer.get(x2));
        sizes[x1] = buffer.get(x1).getLongSizeInBytes();
        pq.add(x1);
      } else {
        buffer.set(x1, RoaringBitmap.lazyor(buffer.get(x1), buffer.get(x2)));
        sizes[x1] = buffer.get(x1).getLongSizeInBytes();
        istmp[x1] = true;
        pq.add(x1);
      }
    }
    RoaringBitmap answer = buffer.get(pq.poll());
    answer.repairAfterLazy();
    return answer;
  }

  /**
   * Uses a priority queue to compute the or aggregate.
   *
   * This function runs in linearithmic (O(n log n)) time with respect to the number of bitmaps.
   *
   * @param bitmaps input bitmaps
   * @return aggregated bitmap
   * @see #horizontal_or(RoaringBitmap...)
   */
  public static RoaringBitmap priorityqueue_or(RoaringBitmap... bitmaps) {
    if (bitmaps.length == 0) {
      return new RoaringBitmap();
    }
    // we buffer the call to getSizeInBytes(), hence the code complexity
    final RoaringBitmap[] buffer = Arrays.copyOf(bitmaps, bitmaps.length);
    final long[] sizes = new long[buffer.length];
    final boolean[] istmp = new boolean[buffer.length];
    for (int k = 0; k < sizes.length; ++k) {
      sizes[k] = buffer[k].getLongSizeInBytes();
    }
    PriorityQueue<Integer> pq = new PriorityQueue<>(128, new Comparator<Integer>() {
      @Override
      public int compare(Integer a, Integer b) {
        return (int) (sizes[a] - sizes[b]);
      }
    });
    for (int k = 0; k < sizes.length; ++k) {
      pq.add(k);
    }
    while (pq.size() > 1) {
      Integer x1 = pq.poll();
      Integer x2 = pq.poll();
      if (istmp[x2] && istmp[x1]) {
        buffer[x1] = RoaringBitmap.lazyorfromlazyinputs(buffer[x1], buffer[x2]);
        sizes[x1] = buffer[x1].getLongSizeInBytes();
        istmp[x1] = true;
        pq.add(x1);
      } else if (istmp[x2]) {
        buffer[x2].lazyor(buffer[x1]);
        sizes[x2] = buffer[x2].getLongSizeInBytes();
        pq.add(x2);
      } else if (istmp[x1]) {
        buffer[x1].lazyor(buffer[x2]);
        sizes[x1] = buffer[x1].getLongSizeInBytes();
        pq.add(x1);
      } else {
        buffer[x1] = RoaringBitmap.lazyor(buffer[x1], buffer[x2]);
        sizes[x1] = buffer[x1].getLongSizeInBytes();
        istmp[x1] = true;
        pq.add(x1);
      }
    }
    RoaringBitmap answer = buffer[pq.poll()];
    answer.repairAfterLazy();
    return answer;
  }

  /**
   * Uses a priority queue to compute the xor aggregate.
   *
   * This function runs in linearithmic (O(n log n)) time with respect to the number of bitmaps.
   *
   * @param bitmaps input bitmaps
   * @return aggregated bitmap
   * @see #horizontal_xor(RoaringBitmap...)
   */
  public static RoaringBitmap priorityqueue_xor(RoaringBitmap... bitmaps) {
    // TODO: This code could be faster, see priorityqueue_or
    if (bitmaps.length == 0) {
      return new RoaringBitmap();
    }

    PriorityQueue<RoaringBitmap> pq =
        new PriorityQueue<>(bitmaps.length, new Comparator<RoaringBitmap>() {
          @Override
          public int compare(RoaringBitmap a, RoaringBitmap b) {
            return (int)(a.getLongSizeInBytes() - b.getLongSizeInBytes());
          }
        });
    Collections.addAll(pq, bitmaps);
    while (pq.size() > 1) {
      RoaringBitmap x1 = pq.poll();
      RoaringBitmap x2 = pq.poll();
      pq.add(RoaringBitmap.xor(x1, x2));
    }
    return pq.poll();
  }

  /**
   * Compute overall XOR between bitmaps.
   *
   *
   * @param bitmaps input bitmaps
   * @return aggregated bitmap
   */
  public static RoaringBitmap xor(Iterator<? extends RoaringBitmap> bitmaps) {
    return naive_xor(bitmaps);
  }

  /**
   * Compute overall XOR between bitmaps.
   *
   *
   * @param bitmaps input bitmaps
   * @return aggregated bitmap
   */
  public static RoaringBitmap xor(RoaringBitmap... bitmaps) {
    return naive_xor(bitmaps);
  }

  /**
   * Private constructor to prevent instantiation of utility class
   */
  private FastAggregation() {

  }

  private static class OrderedContainer implements Comparable {
    private final int bitmapIndex;
    private char key;
    private int containerIndex;
    private int rank;

    private OrderedContainer(char key, int bitmapIndex, int containerIndex, int rank) {
      this.key = key;
      this.bitmapIndex = bitmapIndex;
      this.containerIndex = containerIndex;
      this.rank = rank;
    }

    @Override
    public int compareTo(Object o) {
      if (o instanceof OrderedContainer) {
        OrderedContainer cr = (OrderedContainer) o;
        if (key < cr.key) {
          return -1;
        } else if (key > cr.key) {
          return 1;
        }
        if (rank < cr.rank) { // higher ranks come first
          return 1;
        }
        if (rank > cr.rank) {
          return -1;
        }
      }
      return 0;
    }

    public void next(char key, int rank) {
      this.key = key;
      this.rank = rank;
      containerIndex++;
    }
  }

  public static class WorkShyOrStrategy {
    public WorkShyOrStrategy(Algorithm algorithm) {
      this.algorithm = algorithm;
      this.ranker = algorithm == Algorithm.ON_RANGE_APPLY_AND_NOT
          ? RUN_THEN_ARRAY_THEN_BITMAP_HUGE_CONTAINER_FIRST
          : RUN_THEN_ARRAY_THEN_BITMAP_SMALL_CONTAINER_FIRST;
    }

    public WorkShyOrStrategy(Algorithm algorithm, ContainerRanker ranker) {
      this.algorithm = algorithm;
      this.ranker = ranker;
    }

    public ContainerRanker getRanker() {
      return ranker;
    }


    public enum Algorithm {
      OR_THEN_NOT_IN_RANGE,
      ON_RANGE_APPLY_AND_NOT,
      NEGATE_FIRST_OR_THEN_NOT_IN_RANGE,

      // TODO add missing algorithm variants
      OR_THEN_NOT_IN_RANGE_KEYS_ON_BITMAP,
      ON_RANGE_APPLY_AND_NOT_KEYS_ON_BITMAP,
      NEGATE_FIRST_OR_THEN_NOT_IN_RANGE_KEYS_ON_BITMAP
      ;
    }

    ;
    private final ContainerRanker ranker;
    private final Algorithm algorithm;

    public boolean negateFirst() {
      return this.algorithm == Algorithm.NEGATE_FIRST_OR_THEN_NOT_IN_RANGE;
    }
  }

  public static WorkShyOrStrategy DEFAULT_RANGE_AND_NOT_STRATEGY =
      new WorkShyOrStrategy(Algorithm.ON_RANGE_APPLY_AND_NOT);

  public interface ContainerRanker {
    int getRank(Container container);
  }
  public static ContainerRanker RUN_THEN_ARRAY_THEN_BITMAP_HUGE_CONTAINER_FIRST =
      new ContainerRanker() {
        @Override
        public int getRank(Container container) {
            if (container instanceof RunContainer) {
              // we intentionally avoid computing cardinality as it is not cheap
              return 1000_000;
            } else if (container instanceof ArrayContainer) {
              return  500_000 + container.getCardinality();
            } else { // BitmapContainer
              return  container.getCardinality();
            }
          }
        };
  public static ContainerRanker RUN_THEN_ARRAY_THEN_BITMAP_SMALL_CONTAINER_FIRST =
      new ContainerRanker() {
        @Override
        public int getRank(Container container) {
          if (container instanceof RunContainer) {
            // we intentionally avoid computing cardinality as it is not cheap
            return 1000_000;
          } else if (container instanceof ArrayContainer) {
            return  500_000 - container.getCardinality();
          } else { // BitmapContainer
            return  -container.getCardinality();
          }
        }
      };
}