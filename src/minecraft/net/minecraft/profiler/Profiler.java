package net.minecraft.profiler;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class Profiler
{
    private static final Logger logger = LogManager.getLogger();
    private final List<String> sectionList = Lists.newArrayList();
    private final List<Long> timestampList = Lists.newArrayList();
    public boolean profilingEnabled;
    private String profilingSection = "";
    private final Map<String, Long> profilingMap = Maps.newHashMap();

    public void clearProfiling()
    {
        this.profilingMap.clear();
        this.profilingSection = "";
        this.sectionList.clear();
    }

    public void startSection(String name)
    {
        if (this.profilingEnabled)
        {
            if (this.profilingSection.length() > 0)
            {
                this.profilingSection = this.profilingSection + ".";
            }

            this.profilingSection = this.profilingSection + name;
            this.sectionList.add(this.profilingSection);
            this.timestampList.add(System.nanoTime());
        }
    }

    public void endSection()
    {
        if (this.profilingEnabled)
        {
            long endTime = System.nanoTime();
            long startTime = this.timestampList.remove(this.timestampList.size() - 1);
            this.sectionList.remove(this.sectionList.size() - 1);
            long elapsedTime = endTime - startTime;

            if (this.profilingMap.containsKey(this.profilingSection))
            {
                this.profilingMap.put(this.profilingSection, this.profilingMap.get(this.profilingSection) + elapsedTime);
            }
            else
            {
                this.profilingMap.put(this.profilingSection, elapsedTime);
            }

            if (elapsedTime > 100000000L)
            {
                logger.warn("Something's taking too long! '" + this.profilingSection + "' took aprox " + elapsedTime / 1000000.0 + " ms");
            }

            this.profilingSection = !this.sectionList.isEmpty() ? this.sectionList.get(this.sectionList.size() - 1) : "";
        }
    }

    public List<Profiler.Result> getProfilingData(String profilerName)
    {
        if (!this.profilingEnabled)
        {
            return null;
        }

        String sectionName = profilerName;
        long rootTime = this.profilingMap.containsKey("root") ? this.profilingMap.get("root") : 0L;
        long recordedTime = this.profilingMap.containsKey(profilerName) ? this.profilingMap.get(profilerName) : -1L;
        List<Profiler.Result> list = Lists.newArrayList();

        if (profilerName.length() > 0)
        {
            profilerName = profilerName + ".";
        }

        long sectionTime = 0L;

        for (String string : this.profilingMap.keySet())
        {
            if (string.length() > profilerName.length() && string.startsWith(profilerName) && string.indexOf(".", profilerName.length() + 1) < 0)
            {
                sectionTime += this.profilingMap.get(string);
            }
        }

        float childrenTime = (float)sectionTime;

        if (sectionTime < recordedTime)
        {
            sectionTime = recordedTime;
        }

        if (rootTime < sectionTime)
        {
            rootTime = sectionTime;
        }

        for (String childSection : this.profilingMap.keySet())
        {
            if (childSection.length() > profilerName.length() && childSection.startsWith(profilerName) && childSection.indexOf(".", profilerName.length() + 1) < 0)
            {
                long childTime = this.profilingMap.get(childSection);
                double usePercentage = childTime * 100.0 / sectionTime;
                double totalUsePercentage = childTime * 100.0 / rootTime;
                String childName = childSection.substring(profilerName.length());
                list.add(new Profiler.Result(childName, usePercentage, totalUsePercentage));
            }
        }

        for (String sectionKey : this.profilingMap.keySet())
        {
            this.profilingMap.put(sectionKey, this.profilingMap.get(sectionKey) * 999L / 1000L);
        }

        if ((float)sectionTime > childrenTime)
        {
            list.add(new Profiler.Result("unspecified", ((float)sectionTime - childrenTime) * 100.0 / sectionTime, ((float)sectionTime - childrenTime) * 100.0 / rootTime));
        }

        Collections.sort(list);
        list.add(0, new Profiler.Result(sectionName, 100.0, sectionTime * 100.0 / rootTime));
        return list;
    }

    public void endStartSection(String name)
    {
        this.endSection();
        this.startSection(name);
    }

    public String getNameOfLastSection()
    {
        return this.sectionList.size() == 0 ? "[UNKNOWN]" : this.sectionList.get(this.sectionList.size() - 1);
    }

    public static final class Result implements Comparable<Profiler.Result>
    {
        public double usePercentage;
        public double totalUsePercentage;
        public String profilerName;

        public Result(String profilerName, double usePercentage, double totalUsePercentage)
        {
            this.profilerName = profilerName;
            this.usePercentage = usePercentage;
            this.totalUsePercentage = totalUsePercentage;
        }

        public int compareTo(Profiler.Result p_compareTo_1_)
        {
            if (p_compareTo_1_.usePercentage < this.usePercentage)
            {
                return -1;
            }
            else
            {
                return p_compareTo_1_.usePercentage > this.usePercentage ? 1 : p_compareTo_1_.profilerName.compareTo(this.profilerName);
            }
        }

        public int getColor()
        {
            return (this.profilerName.hashCode() & 11184810) + 4473924;
        }
    }
}
